package com.iteleme.backend.service.impl;

import com.iteleme.backend.constant.BusinessStatus;
import com.iteleme.backend.constant.FoodStatus;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.context.LoginUser;
import com.iteleme.backend.dto.CartItemSaveRequest;
import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.Cart;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.mapper.CartMapper;
import com.iteleme.backend.service.AccessService;
import com.iteleme.backend.service.support.EntityLookupSupport;
import com.iteleme.backend.vo.CartItemVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CartServiceImplTest {

    @Mock
    private CartMapper cartMapper;

    @Mock
    private AccessService accessService;

    @Mock
    private EntityLookupSupport entityLookupSupport;

    private CartServiceImpl cartService;

    @BeforeEach
    void setUp() {
        cartService = new CartServiceImpl(cartMapper, accessService, entityLookupSupport);
        CurrentUserContext.set(new LoginUser(7, UserRole.CUSTOMER, "token"));
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void addShouldAccumulateQuantityWhenItemAlreadyExists() {
        Business business = Business.builder().id(1).name("老王面馆").status(BusinessStatus.OPEN).build();
        Food food = Food.builder().id(2).businessId(1).name("牛肉面").price(new BigDecimal("18.00"))
                .status(FoodStatus.ONLINE).build();
        Cart existing = new Cart(50, 7, 1, 2, 2);

        when(entityLookupSupport.requireActiveBusiness(1)).thenReturn(business);
        when(entityLookupSupport.requireFood(2)).thenReturn(food);
        when(cartMapper.findByUserAndFood(7, 2)).thenReturn(existing);

        CartItemVO vo = cartService.add(new CartItemSaveRequest(1, 2, null));

        verify(accessService).ensureCustomer();
        verify(cartMapper).updateQuantity(7, 2, 3);
        assertEquals(3, vo.cart().getQuantity());
    }

    @Test
    void addShouldRejectClosedBusiness() {
        Business closed = Business.builder().id(1).status(BusinessStatus.CLOSED).build();
        when(entityLookupSupport.requireActiveBusiness(1)).thenReturn(closed);

        assertThrows(ForbiddenException.class, () -> cartService.add(new CartItemSaveRequest(1, 2, 1)));
    }

    @Test
    void addShouldRejectNonPositiveQuantity() {
        assertThrows(BadRequestException.class, () -> cartService.add(new CartItemSaveRequest(1, 2, 0)));
    }
}
