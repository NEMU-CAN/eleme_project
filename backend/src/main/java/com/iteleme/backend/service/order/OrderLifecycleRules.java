package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.exception.BadRequestException;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * 订单生命周期合法状态转换表，替代硬编码的多重 if-else 判断。
 */
public final class OrderLifecycleRules {
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED_TRANSITIONS;

    static {
        Map<OrderStatus, Set<OrderStatus>> map = new EnumMap<>(OrderStatus.class);
        map.put(OrderStatus.UNPAID, EnumSet.of(OrderStatus.PAID, OrderStatus.CANCELED));
        map.put(OrderStatus.PAID, EnumSet.of(OrderStatus.COMPLETED));
        map.put(OrderStatus.COMPLETED, EnumSet.noneOf(OrderStatus.class));
        map.put(OrderStatus.CANCELED, EnumSet.noneOf(OrderStatus.class));
        ALLOWED_TRANSITIONS = Map.copyOf(map);
    }

    private OrderLifecycleRules() {
    }

    public static boolean canTransit(OrderStatus currentStatus, OrderStatus targetStatus) {
        if (currentStatus == null || targetStatus == null) {
            return false;
        }
        return ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(targetStatus);
    }

    public static void validate(OrderStatus currentStatus, OrderStatus targetStatus) {
        if (!canTransit(currentStatus, targetStatus)) {
            throw new BadRequestException("当前订单状态不允许这样修改");
        }
    }
}
