package com.iteleme.backend.service.impl;

import com.iteleme.backend.common.FieldErrorVO;
import com.iteleme.backend.common.PageResult;
import com.iteleme.backend.constant.BusinessStatus;
import com.iteleme.backend.constant.FoodStatus;
import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.dto.OrderCreateRequest;
import com.iteleme.backend.dto.OrderStatusRequest;
import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.Cart;
import com.iteleme.backend.entity.DeliveryAddress;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.entity.OrderDetail;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.entity.User;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.exception.ConflictException;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.exception.NotFoundException;
import com.iteleme.backend.mapper.AddressMapper;
import com.iteleme.backend.mapper.CartMapper;
import com.iteleme.backend.mapper.OrderMapper;
import com.iteleme.backend.service.AccessService;
import com.iteleme.backend.service.OrderService;
import com.iteleme.backend.service.order.OrderSnapshotAssembler;
import com.iteleme.backend.service.order.OrderStockManager;
import com.iteleme.backend.service.order.OrderTransitionValidator;
import com.iteleme.backend.service.support.EntityLookupSupport;
import com.iteleme.backend.service.support.UserValidator;
import com.iteleme.backend.vo.OrderDetailVO;
import com.iteleme.backend.vo.OrderSummaryVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final OrderMapper orderMapper;
    private final CartMapper cartMapper;
    private final AddressMapper addressMapper;
    private final AccessService accessService;
    private final UserValidator userValidator;
    private final EntityLookupSupport entityLookupSupport;
    private final OrderStockManager orderStockManager;
    private final OrderTransitionValidator orderTransitionValidator;
    private final OrderSnapshotAssembler orderSnapshotAssembler;

    @Override
    @Transactional
    public OrderDetailVO create(OrderCreateRequest request) {
        accessService.ensureCustomer();
        Integer userId = CurrentUserContext.userId();
        User user = userValidator.requireActive(userId);
        List<Cart> carts = cartMapper.list(userId, request.businessId());
        if (carts.isEmpty()) {
            throw new ConflictException("购物车为空", List.of(new FieldErrorVO("cart", "购物车为空")));
        }

        Business business = entityLookupSupport.requireActiveBusiness(request.businessId());
        if (business.getStatus() != BusinessStatus.OPEN) {
            throw new ConflictException("商家未营业", List.of(new FieldErrorVO("businessId", "商家未营业")));
        }
        DeliveryAddress address = loadOwnedAddress(request.deliveryAddressId(), userId);
        List<OrderDetail> details = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Cart cart : carts) {
            Food food = entityLookupSupport.requireFood(cart.getFoodId());
            if (!food.getBusinessId().equals(request.businessId())) {
                throw new BadRequestException("购物车数据异常");
            }
            if (food.getStatus() != FoodStatus.ONLINE) {
                throw new ConflictException("商品已下架", List.of(new FieldErrorVO("foodId", "商品已下架")));
            }
            if (food.getStock() < cart.getQuantity()) {
                throw new ConflictException("库存不足", List.of(new FieldErrorVO("stock", "库存不足")));
            }
            BigDecimal subtotal = food.getPrice().multiply(BigDecimal.valueOf(cart.getQuantity()));
            totalAmount = totalAmount.add(subtotal);
            details.add(orderSnapshotAssembler.buildDetail(food, cart.getQuantity(), subtotal));
        }

        // 先预占库存，确保未支付订单已经锁定商品数量。
        orderStockManager.reserve(details);

        Orders order = Orders.builder()
                .id(orderMapper.nextId())
                .orderNo(buildOrderNo(userId))
                .userId(userId)
                .businessId(business.getId())
                .userNickname(user.getNickname())
                .userPhone(user.getPhone())
                .businessName(business.getName())
                .businessAddress(business.getAddress())
                .receiverName(address.getContactName())
                .receiverTel(address.getContactTel())
                .receiverGender(address.getContactGender())
                .receiverAddress(address.getAddress())
                .orderDate(LocalDateTime.now())
                .deliveryPrice(business.getDeliveryPrice())
                .totalAmount(totalAmount)
                .actualAmount(totalAmount.add(business.getDeliveryPrice()))
                .deliveryAddressId(address.getId())
                .orderStatus(OrderStatus.UNPAID)
                .build();
        orderMapper.insert(order);
        for (OrderDetail detail : details) {
            detail.setOrderId(order.getId());
            detail.setId(orderMapper.nextDetailId());
            orderMapper.insertDetail(detail);
        }

        cartMapper.clearByUserAndBusiness(userId, request.businessId());
        return get(order.getId());
    }

    @Override
    public PageResult<OrderSummaryVO> list(Integer businessId, OrderStatus orderStatus, int page, int pageSize) {
        int normalizedPage = PageResult.normalizePage(page);
        int normalizedPageSize = PageResult.normalizePageSize(pageSize);
        Integer userId = CurrentUserContext.userId();
        UserRole role = CurrentUserContext.role();
        List<Integer> ownedBusinessIds = null;
        if (role == UserRole.BUSINESS) {
            ownedBusinessIds = accessService.ownedBusinessIds(userId);
            if (businessId != null && !ownedBusinessIds.contains(businessId)) {
                throw new ForbiddenException("无权查看该商家的订单");
            }
            if (ownedBusinessIds.isEmpty() && businessId == null) {
                return PageResult.of(0, normalizedPage, normalizedPageSize, List.of());
            }
        }
        long total = orderMapper.count(userId, role, ownedBusinessIds, businessId, orderStatus);
        List<Orders> orders = orderMapper.list(
                userId,
                role,
                ownedBusinessIds,
                businessId,
                orderStatus,
                (normalizedPage - 1) * normalizedPageSize,
                normalizedPageSize
        );
        List<OrderSummaryVO> records = new ArrayList<>(orders.size());
        for (Orders order : orders) {
            records.add(orderSnapshotAssembler.toSummaryVO(order, orderMapper.details(order.getId())));
        }
        return PageResult.of(total, normalizedPage, normalizedPageSize, records);
    }

    @Override
    public OrderDetailVO get(Integer id) {
        Orders order = loadOrder(id);
        orderTransitionValidator.ensureReadable(order);
        return orderSnapshotAssembler.toDetailVO(order, orderMapper.details(order.getId()));
    }

    @Override
    @Transactional
    public void status(Integer id, OrderStatusRequest request) {
        Orders order = loadOrder(id);
        orderTransitionValidator.ensureReadable(order);
        OrderStatus targetStatus = request.orderStatus();
        orderTransitionValidator.ensureTransitionAllowed(order, targetStatus);
        if (Objects.equals(order.getOrderStatus(), targetStatus)) {
            throw new BadRequestException("订单状态未发生变化");
        }

        int affected = orderMapper.updateStatusIfMatch(order.getId(), order.getOrderStatus(), targetStatus);
        if (affected == 0) {
            throw new ConflictException("订单状态已变化");
        }

        if (targetStatus == OrderStatus.PAID) {
            orderStockManager.consumeReserved(orderMapper.details(order.getId()));
        } else if (targetStatus == OrderStatus.CANCELED) {
            orderStockManager.releaseReserved(orderMapper.details(order.getId()));
        }
    }

    private Orders loadOrder(Integer id) {
        Orders order = orderMapper.findById(id);
        if (order == null) {
            throw new NotFoundException("订单不存在");
        }
        return order;
    }

    private DeliveryAddress loadOwnedAddress(Integer addressId, Integer userId) {
        DeliveryAddress address = addressMapper.findByIdAny(addressId);
        if (address == null) {
            throw new NotFoundException("收货地址不存在");
        }
        if (!address.getUserId().equals(userId)) {
            throw new ForbiddenException("无权使用该地址");
        }
        return address;
    }

    private String buildOrderNo(Integer userId) {
        return "O" + System.currentTimeMillis() + userId + ThreadLocalRandom.current().nextInt(1000, 10000);
    }
}
