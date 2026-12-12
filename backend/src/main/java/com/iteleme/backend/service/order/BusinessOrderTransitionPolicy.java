package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.service.AccessService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 商家角色的订单访问与状态流转策略：仅名下店铺订单可查看/修改，且仅允许将已支付订单标记为已完成。
 */
@Component
@RequiredArgsConstructor
public class BusinessOrderTransitionPolicy implements OrderTransitionPolicy {
    private final AccessService accessService;

    @Override
    public UserRole supportedRole() {
        return UserRole.BUSINESS;
    }

    @Override
    public void ensureReadable(Orders order, Integer operatorId) {
        if (!ownsBusiness(order, operatorId)) {
            throw new ForbiddenException("无权查看订单");
        }
    }

    @Override
    public void ensureTransitionAllowed(Orders order, OrderStatus targetStatus, Integer operatorId) {
        if (!ownsBusiness(order, operatorId)) {
            throw new ForbiddenException("无权修改订单");
        }
        if (order.getOrderStatus() != OrderStatus.PAID || targetStatus != OrderStatus.COMPLETED) {
            throw new BadRequestException("当前订单状态不允许这样修改");
        }
        OrderLifecycleRules.validate(order.getOrderStatus(), targetStatus);
    }

    private boolean ownsBusiness(Orders order, Integer operatorId) {
        List<Integer> ownedBusinessIds = accessService.ownedBusinessIds(operatorId);
        return ownedBusinessIds.contains(order.getBusinessId());
    }
}
