package com.iteleme.backend.service.order;

import com.iteleme.backend.constant.OrderStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.context.LoginUser;
import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.service.AccessService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderTransitionValidatorTest {

    @Mock
    private AccessService accessService;

    private OrderTransitionValidator validator;

    @BeforeEach
    void setUp() {
        validator = new OrderTransitionValidator(List.of(
                new CustomerOrderTransitionPolicy(),
                new BusinessOrderTransitionPolicy(accessService),
                new AdminOrderTransitionPolicy()
        ));
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void customerShouldPayOrCancelOwnUnpaidOrderOnly() {
        Orders unpaid = Orders.builder().id(1).userId(10).businessId(100).orderStatus(OrderStatus.UNPAID).build();
        CurrentUserContext.set(new LoginUser(10, UserRole.CUSTOMER, "token"));

        assertDoesNotThrow(() -> validator.ensureReadable(unpaid));
        assertDoesNotThrow(() -> validator.ensureTransitionAllowed(unpaid, OrderStatus.PAID));
        assertDoesNotThrow(() -> validator.ensureTransitionAllowed(unpaid, OrderStatus.CANCELED));
        // 顾客不能直接完单
        assertThrows(BadRequestException.class, () -> validator.ensureTransitionAllowed(unpaid, OrderStatus.COMPLETED));

        // 其他顾客越权访问/修改应被拒绝
        CurrentUserContext.set(new LoginUser(99, UserRole.CUSTOMER, "token"));
        assertThrows(ForbiddenException.class, () -> validator.ensureReadable(unpaid));
        assertThrows(ForbiddenException.class, () -> validator.ensureTransitionAllowed(unpaid, OrderStatus.PAID));
    }

    @Test
    void businessShouldCompletePaidOrderForOwnedShopOnly() {
        Orders paid = Orders.builder().id(2).userId(10).businessId(100).orderStatus(OrderStatus.PAID).build();
        CurrentUserContext.set(new LoginUser(20, UserRole.BUSINESS, "token"));
        when(accessService.ownedBusinessIds(20)).thenReturn(List.of(100));

        assertDoesNotThrow(() -> validator.ensureReadable(paid));
        assertDoesNotThrow(() -> validator.ensureTransitionAllowed(paid, OrderStatus.COMPLETED));
        // 商家不能把已支付订单取消
        assertThrows(BadRequestException.class, () -> validator.ensureTransitionAllowed(paid, OrderStatus.CANCELED));

        // 非名下店铺越权拒绝
        Orders otherShopOrder = Orders.builder().id(3).userId(10).businessId(999).orderStatus(OrderStatus.PAID).build();
        assertThrows(ForbiddenException.class, () -> validator.ensureReadable(otherShopOrder));
        assertThrows(ForbiddenException.class, () -> validator.ensureTransitionAllowed(otherShopOrder, OrderStatus.COMPLETED));
    }

    @Test
    void adminShouldFollowLifecycleRulesAcrossAllOrders() {
        Orders unpaid = Orders.builder().id(4).userId(10).businessId(100).orderStatus(OrderStatus.UNPAID).build();
        Orders completed = Orders.builder().id(5).userId(10).businessId(100).orderStatus(OrderStatus.COMPLETED).build();
        CurrentUserContext.set(new LoginUser(1, UserRole.ADMIN, "token"));

        assertDoesNotThrow(() -> validator.ensureReadable(unpaid));
        assertDoesNotThrow(() -> validator.ensureTransitionAllowed(unpaid, OrderStatus.PAID));
        // 即使管理员也不能从未支付直接跳到已完成，或从已完成逆向回退
        assertThrows(BadRequestException.class, () -> validator.ensureTransitionAllowed(unpaid, OrderStatus.COMPLETED));
        assertThrows(BadRequestException.class, () -> validator.ensureTransitionAllowed(completed, OrderStatus.CANCELED));
    }
}
