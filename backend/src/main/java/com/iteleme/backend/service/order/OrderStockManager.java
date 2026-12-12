package com.iteleme.backend.service.order;

import com.iteleme.backend.common.FieldErrorVO;
import com.iteleme.backend.entity.OrderDetail;
import com.iteleme.backend.exception.ConflictException;
import com.iteleme.backend.mapper.FoodMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.function.ToIntBiFunction;

/**
 * 订单库存协同管理器（单一职责原则 SRP：专门负责订单商品库存的预占、核销与释放）。
 */
@Component
@RequiredArgsConstructor
public class OrderStockManager {
    private final FoodMapper foodMapper;

    public void reserve(List<OrderDetail> details) {
        applyStockChange(details, foodMapper::reserveStock);
    }

    public void consumeReserved(List<OrderDetail> details) {
        applyStockChange(details, foodMapper::consumeReservedStock);
    }

    public void releaseReserved(List<OrderDetail> details) {
        applyStockChange(details, foodMapper::releaseReservedStock);
    }

    private void applyStockChange(List<OrderDetail> details, ToIntBiFunction<Integer, Integer> stockOperation) {
        for (OrderDetail detail : details) {
            int affected = stockOperation.applyAsInt(detail.getFoodId(), detail.getQuantity());
            if (affected == 0) {
                throw new ConflictException("库存不足", List.of(new FieldErrorVO("stock", "库存不足")));
            }
        }
    }
}
