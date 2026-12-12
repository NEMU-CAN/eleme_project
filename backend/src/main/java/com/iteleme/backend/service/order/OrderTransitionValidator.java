package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.exception.ForbiddenException;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 订单访问与状态流转校验上下文（自动注册并路由各角色的 OrderTransitionPolicy）。
 */
@Component
public class OrderTransitionValidator {
    private final Map<UserRole, OrderTransitionPolicy> policies;

    public OrderTransitionValidator(List<OrderTransitionPolicy> policyList) {
        Map<UserRole, OrderTransitionPolicy> map = new EnumMap<>(UserRole.class);
        for (OrderTransitionPolicy policy : policyList) {
            map.put(policy.supportedRole(), policy);
        }
        this.policies = Map.copyOf(map);
    }

    public void ensureReadable(Orders order) {
        UserRole role = CurrentUserContext.role();
        OrderTransitionPolicy policy = policies.get(role);
        if (policy == null) {
            throw new ForbiddenException("无权查看订单");
        }
        policy.ensureReadable(order, CurrentUserContext.userId());
    }

    public void ensureTransitionAllowed(Orders order, OrderStatus targetStatus) {
        UserRole role = CurrentUserContext.role();
        OrderTransitionPolicy policy = policies.get(role);
        if (policy == null) {
            throw new ForbiddenException("无权修改订单");
        }
        policy.ensureTransitionAllowed(order, targetStatus, CurrentUserContext.userId());
    }
}
