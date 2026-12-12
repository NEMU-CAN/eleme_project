package com.iteleme.backend.service.order;

import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.DeliveryAddress;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.entity.OrderDetail;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.vo.DeliveryAddressVO;
import com.iteleme.backend.vo.OrderDetailVO;
import com.iteleme.backend.vo.OrderSummaryVO;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

/**
 * 订单快照与视图对象装配器（单一职责原则 SRP：隔离快照还原与 VO 组装细节）。
 */
@Component
public class OrderSnapshotAssembler {

    public OrderDetail buildDetail(Food food, Integer quantity, BigDecimal subtotal) {
        return new OrderDetail(
                null,
                null,
                food.getId(),
                quantity,
                food.getName(),
                food.getPrice(),
                subtotal
        );
    }

    public OrderDetailVO toDetailVO(Orders order, List<OrderDetail> details) {
        return new OrderDetailVO(order, snapshotAddress(order), details);
    }

    public OrderSummaryVO toSummaryVO(Orders order, List<OrderDetail> details) {
        Business business = snapshotBusiness(order);
        DeliveryAddressVO addressVO = DeliveryAddressVO.from(snapshotAddress(order));
        int itemCount = details == null ? 0 : details.size();
        return new OrderSummaryVO(order, business, addressVO, itemCount);
    }

    public DeliveryAddress snapshotAddress(Orders order) {
        return DeliveryAddress.builder()
                .id(order.getDeliveryAddressId())
                .userId(order.getUserId())
                .address(order.getReceiverAddress())
                .contactName(order.getReceiverName())
                .contactTel(order.getReceiverTel())
                .contactGender(order.getReceiverGender())
                .isDeleted(DeliveryAddress.NOT_DELETED)
                .build();
    }

    public Business snapshotBusiness(Orders order) {
        // 订单详情和列表都只读快照，避免商家后续改名改地址影响历史订单。
        return Business.builder()
                .id(order.getBusinessId())
                .name(order.getBusinessName())
                .address(order.getBusinessAddress())
                .deliveryPrice(order.getDeliveryPrice())
                .build();
    }
}
