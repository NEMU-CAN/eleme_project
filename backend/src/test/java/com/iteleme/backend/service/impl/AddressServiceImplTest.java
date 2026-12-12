package com.iteleme.backend.service.impl;

import com.iteleme.backend.constant.CommonConstants;
import com.iteleme.backend.constant.GenderType;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.context.LoginUser;
import com.iteleme.backend.dto.DeliveryAddressSaveRequest;
import com.iteleme.backend.entity.DeliveryAddress;
import com.iteleme.backend.exception.NotFoundException;
import com.iteleme.backend.mapper.AddressMapper;
import com.iteleme.backend.vo.DeliveryAddressVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AddressServiceImplTest {

    @Mock
    private AddressMapper addressMapper;

    private AddressServiceImpl addressService;

    @BeforeEach
    void setUp() {
        addressService = new AddressServiceImpl(addressMapper);
        CurrentUserContext.set(new LoginUser(10, UserRole.CUSTOMER, "token"));
    }

    @AfterEach
    void tearDown() {
        CurrentUserContext.clear();
    }

    @Test
    void createShouldUseDefaultGenderAndNotDeletedFlag() {
        when(addressMapper.nextId()).thenReturn(1001);
        DeliveryAddressSaveRequest request = new DeliveryAddressSaveRequest("软件园A座", "张三", "13800138000", null);

        DeliveryAddressVO vo = addressService.create(request);

        ArgumentCaptor<DeliveryAddress> captor = ArgumentCaptor.forClass(DeliveryAddress.class);
        verify(addressMapper).insert(captor.capture());
        DeliveryAddress saved = captor.getValue();
        assertEquals(1001, saved.getId());
        assertEquals(10, saved.getUserId());
        assertEquals(GenderType.SECRET, saved.getContactGender());
        assertEquals(CommonConstants.NOT_DELETED, saved.getIsDeleted());
        assertEquals("软件园A座", vo.address());
    }

    @Test
    void getShouldThrowWhenAddressNotFound() {
        when(addressMapper.findById(99, 10)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> addressService.get(99));
    }
}
