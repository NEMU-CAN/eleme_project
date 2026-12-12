package com.iteleme.backend.service.order;

import com.iteleme.backend.entity.OrderDetail;
import com.iteleme.backend.exception.ConflictException;
import com.iteleme.backend.mapper.FoodMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderStockManagerTest {

    @Mock
    private FoodMapper foodMapper;

    private OrderStockManager stockManager;

    @BeforeEach
    void setUp() {
        stockManager = new OrderStockManager(foodMapper);
    }

    @Test
    void shouldReserveConsumeAndReleaseStockWhenAffectedPositive() {
        OrderDetail detail = new OrderDetail(1, 10, 5, 2, "黄焖鸡", new BigDecimal("20.00"), new BigDecimal("40.00"));
        when(foodMapper.reserveStock(5, 2)).thenReturn(1);
        when(foodMapper.consumeReservedStock(5, 2)).thenReturn(1);
        when(foodMapper.releaseReservedStock(5, 2)).thenReturn(1);

        assertDoesNotThrow(() -> stockManager.reserve(List.of(detail)));
        assertDoesNotThrow(() -> stockManager.consumeReserved(List.of(detail)));
        assertDoesNotThrow(() -> stockManager.releaseReserved(List.of(detail)));

        verify(foodMapper).reserveStock(5, 2);
        verify(foodMapper).consumeReservedStock(5, 2);
        verify(foodMapper).releaseReservedStock(5, 2);
    }

    @Test
    void shouldThrowConflictWhenReserveFails() {
        OrderDetail detail = new OrderDetail(1, 10, 5, 2, "黄焖鸡", new BigDecimal("20.00"), new BigDecimal("40.00"));
        when(foodMapper.reserveStock(5, 2)).thenReturn(0);

        assertThrows(ConflictException.class, () -> stockManager.reserve(List.of(detail)));
    }
}
