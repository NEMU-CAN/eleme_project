package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.exception.ForbiddenException;
import org.springframework.stereotype.Component;

/**
 * 顾客角色的订单访问与状态流转策略：仅本人可查看/修改，且仅允许执行支付或取消。
 */
@Component
public class CustomerOrderTransitionPolicy implements OrderTransitionPolicy {
    @Override
    public UserRole supportedRole() {
        return UserRole.CUSTOMER;
    }

    @Override
    public void ensureReadable(Orders order, Integer operatorId) {
        if (!order.getUserId().equals(operatorId)) {
            throw new ForbiddenException("无权查看订单");
        }
    }

    @Override
    public void ensureTransitionAllowed(Orders order, OrderStatus targetStatus, Integer operatorId) {
        if (!order.getUserId().equals(operatorId)) {
            throw new ForbiddenException("无权修改订单");
        }
        if (targetStatus != OrderStatus.PAID && targetStatus != OrderStatus.CANCELED) {
            throw new BadRequestException("当前订单状态不允许这样修改");
        }
        OrderLifecycleRules.validate(order.getOrderStatus(), targetStatus);
    }
}
