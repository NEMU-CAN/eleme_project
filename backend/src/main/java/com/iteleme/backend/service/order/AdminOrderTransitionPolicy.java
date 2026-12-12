package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.entity.Orders;
import org.springframework.stereotype.Component;

/**
 * 管理员角色的订单访问与状态流转策略：拥有全量读权限，可推进任意符合生命周期规则的状态流转。
 */
@Component
public class AdminOrderTransitionPolicy implements OrderTransitionPolicy {
    @Override
    public UserRole supportedRole() {
        return UserRole.ADMIN;
    }

    @Override
    public void ensureReadable(Orders order, Integer operatorId) {
        // 管理员可查看所有订单
    }

    @Override
    public void ensureTransitionAllowed(Orders order, OrderStatus targetStatus, Integer operatorId) {
        OrderLifecycleRules.validate(order.getOrderStatus(), targetStatus);
    }
}
