package com.iteleme.backend.service.impl;

import com.iteleme.backend.constant.BusinessStatus;
import com.iteleme.backend.constant.FoodStatus;
import com.iteleme.backend.constant.GenderType;
import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.constant.UserStatusConstants;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.context.LoginUser;
import com.iteleme.backend.dto.OrderCreateRequest;
import com.iteleme.backend.dto.OrderStatusRequest;
import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.Cart;
import com.iteleme.backend.entity.DeliveryAddress;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.entity.OrderDetail;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.entity.User;
import com.iteleme.backend.exception.ConflictException;
import com.iteleme.backend.mapper.AddressMapper;
import com.iteleme.backend.mapper.CartMapper;
import com.iteleme.backend.mapper.OrderMapper;
import com.iteleme.backend.service.AccessService;
import com.iteleme.backend.service.order.AdminOrderTransitionPolicy;
import com.iteleme.backend.service.order.BusinessOrderTransitionPolicy;
import com.iteleme.backend.service.order.CustomerOrderTransitionPolicy;
import com.iteleme.backend.service.order.OrderSnapshotAssembler;
import com.iteleme.backend.service.order.OrderStockManager;
import com.iteleme.backend.service.order.OrderTransitionValidator;
import com.iteleme.backend.service.support.EntityLookupSupport;
import com.iteleme.backend.service.support.UserValidator;
import com.iteleme.backend.vo.OrderDetailVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @Mock
    private CartMapper cartMapper;

    @Mock
    private AddressMapper addressMapper;

    @Mock
    private AccessService accessService;

    @Mock
    private UserValidator userValidator;

    @Mock
    private EntityLookupSupport entityLookupSupport;

    @Mock
    private OrderStockManager orderStockManager;

    private OrderServiceImpl orderService;

    @BeforeEach
    void setUp() {
        OrderTransitionValidator transitionValidator = new OrderTransitionValidator(List.of(
                new CustomerOrderTransitionPolicy(),
                new BusinessOrderTransitionPolicy(accessService),
                new AdminOrderTransitionPolicy()
        ));
        OrderSnapshotAssembler snapshotAssembler = new OrderSnapshotAssembler();
        orderService = new OrderServiceImpl(
                orderMapper,
                cartMapper,
                addressMapper,
                accessService,
                userValidator,
                entityLookupSupport,
                orderStockManager,
                transitionValidator,
                snapshotAssembler
        );
        CurrentUserContext.set(new LoginUser(10, UserRole.CUSTOMER, "token"));
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void createShouldCalculateAmountsReserveStockAndClearCart() {
        User user = User.builder().id(10).nickname("小明").phone("13800001111")
                .role(UserRole.CUSTOMER).status(UserStatusConstants.ACTIVE).build();
        Business business = Business.builder().id(100).name("美味快餐").address("科技路1号")
                .deliveryPrice(new BigDecimal("4.00")).status(BusinessStatus.OPEN).build();
        DeliveryAddress address = DeliveryAddress.builder().id(200).userId(10).address("宿舍9栋")
                .contactName("小明").contactTel("13800001111").contactGender(GenderType.MALE)
                .isDeleted(DeliveryAddress.NOT_DELETED).build();
        Food food = Food.builder().id(300).businessId(100).name("宫保鸡丁")
                .price(new BigDecimal("15.00")).stock(10).status(FoodStatus.ONLINE).build();
        Cart cart = new Cart(1, 10, 100, 300, 2);

        when(userValidator.requireActive(10)).thenReturn(user);
        when(cartMapper.list(10, 100)).thenReturn(List.of(cart));
        when(entityLookupSupport.requireActiveBusiness(100)).thenReturn(business);
        when(addressMapper.findByIdAny(200)).thenReturn(address);
        when(entityLookupSupport.requireFood(300)).thenReturn(food);
        when(orderMapper.nextId()).thenReturn(9001);
        when(orderMapper.nextDetailId()).thenReturn(8001);

        AtomicReference<Orders> insertedOrder = new AtomicReference<>();
        doAnswer(invocation -> {
            insertedOrder.set(invocation.getArgument(0));
            return 1;
        }).when(orderMapper).insert(any(Orders.class));
        when(orderMapper.findById(9001)).thenAnswer(invocation -> insertedOrder.get());
        when(orderMapper.details(9001)).thenReturn(List.of(
                new OrderDetail(8001, 9001, 300, 2, "宫保鸡丁", new BigDecimal("15.00"), new BigDecimal("30.00"))
        ));

        OrderDetailVO detailVO = orderService.create(new OrderCreateRequest(100, 200));

        verify(accessService).ensureCustomer();
        verify(orderStockManager).reserve(any());
        verify(cartMapper).clearByUserAndBusiness(10, 100);

        Orders saved = insertedOrder.get();
        assertNotNull(saved);
        assertEquals(new BigDecimal("30.00"), saved.getTotalAmount());
        assertEquals(new BigDecimal("34.00"), saved.getActualAmount());
        assertEquals(OrderStatus.UNPAID, saved.getOrderStatus());
        assertEquals(9001, detailVO.order().getId());
    }

    @Test
    void createShouldRejectEmptyCart() {
        User user = User.builder().id(10).status(UserStatusConstants.ACTIVE).build();
        when(userValidator.requireActive(10)).thenReturn(user);
        when(cartMapper.list(10, 100)).thenReturn(List.of());

        assertThrows(ConflictException.class, () -> orderService.create(new OrderCreateRequest(100, 200)));
    }

    @Test
    void statusPaidShouldConsumeReservedStock() {
        Orders unpaid = Orders.builder().id(9001).userId(10).businessId(100).orderStatus(OrderStatus.UNPAID).build();
        List<OrderDetail> details = List.of(
                new OrderDetail(8001, 9001, 300, 2, "宫保鸡丁", new BigDecimal("15.00"), new BigDecimal("30.00"))
        );
        when(orderMapper.findById(9001)).thenReturn(unpaid);
        when(orderMapper.updateStatusIfMatch(9001, OrderStatus.UNPAID, OrderStatus.PAID)).thenReturn(1);
        when(orderMapper.details(9001)).thenReturn(details);

        orderService.status(9001, new OrderStatusRequest(OrderStatus.PAID));

        verify(orderStockManager).consumeReserved(details);
    }

    @Test
    void statusCancelShouldReleaseReservedStock() {
        Orders unpaid = Orders.builder().id(9001).userId(10).businessId(100).orderStatus(OrderStatus.UNPAID).build();
        List<OrderDetail> details = List.of(
                new OrderDetail(8001, 9001, 300, 2, "宫保鸡丁", new BigDecimal("15.00"), new BigDecimal("30.00"))
        );
        when(orderMapper.findById(9001)).thenReturn(unpaid);
        when(orderMapper.updateStatusIfMatch(9001, OrderStatus.UNPAID, OrderStatus.CANCELED)).thenReturn(1);
        when(orderMapper.details(9001)).thenReturn(details);

        orderService.status(9001, new OrderStatusRequest(OrderStatus.CANCELED));

        verify(orderStockManager).releaseReserved(details);
    }
}
