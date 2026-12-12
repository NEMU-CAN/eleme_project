package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.entity.Orders;

/**
 * 订单访问与状态流转策略接口（策略模式：按用户角色解耦权限与状态变更规则，符合开闭原则 OCP）。
 */
public interface OrderTransitionPolicy {
    UserRole supportedRole();

    void ensureReadable(Orders order, Integer operatorId);

    void ensureTransitionAllowed(Orders order, OrderStatus targetStatus, Integer operatorId);
}
