package com.iteleme.backend.service.impl;

import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.context.LoginUser;
import com.iteleme.backend.entity.BusinessAdmin;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.mapper.BusinessAdminMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessServiceImplTest {

    @Mock
    private BusinessAdminMapper businessAdminMapper;

    private AccessServiceImpl accessService;

    @BeforeEach
    void setUp() {
        accessService = new AccessServiceImpl(businessAdminMapper);
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void ensureCustomerShouldAllowCustomerAndRejectOthers() {
        CurrentUserContext.set(new LoginUser(1, UserRole.CUSTOMER, "token"));
        assertDoesNotThrow(() -> accessService.ensureCustomer());

        CurrentUserContext.set(new LoginUser(2, UserRole.BUSINESS, "token"));
        assertThrows(ForbiddenException.class, () -> accessService.ensureCustomer());
    }

    @Test
    void ensureBusinessOwnerShouldValidateOwnership() {
        CurrentUserContext.set(new LoginUser(2, UserRole.BUSINESS, "token"));
        when(businessAdminMapper.findByUserIdAndBusinessId(2, 100))
                .thenReturn(new BusinessAdmin(1, 2, 100));
        when(businessAdminMapper.findByUserIdAndBusinessId(2, 101))
                .thenReturn(null);

        assertDoesNotThrow(() -> accessService.ensureBusinessOwner(100));
        assertThrows(ForbiddenException.class, () -> accessService.ensureBusinessOwner(101));
    }
}
