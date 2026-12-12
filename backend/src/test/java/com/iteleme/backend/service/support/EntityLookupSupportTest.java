package com.iteleme.backend.service.support;

import com.iteleme.backend.constant.BusinessStatus;
import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.exception.NotFoundException;
import com.iteleme.backend.mapper.BusinessMapper;
import com.iteleme.backend.mapper.FoodMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EntityLookupSupportTest {

    @Mock
    private BusinessMapper businessMapper;

    @Mock
    private FoodMapper foodMapper;

    private EntityLookupSupport entityLookupSupport;

    @BeforeEach
    void setUp() {
        entityLookupSupport = new EntityLookupSupport(businessMapper, foodMapper);
    }

    @Test
    void shouldReturnActiveBusiness() {
        Business business = Business.builder().id(1).name("测试店铺").status(BusinessStatus.OPEN).build();
        when(businessMapper.findById(1)).thenReturn(business);

        Business actual = entityLookupSupport.requireActiveBusiness(1);
        assertEquals(1, actual.getId());
    }

    @Test
    void shouldThrowWhenBusinessDeletedOrMissing() {
        when(businessMapper.findById(1)).thenReturn(null);
        assertThrows(NotFoundException.class, () -> entityLookupSupport.requireActiveBusiness(1));

        Business deleted = Business.builder().id(2).status(BusinessStatus.DELETED).build();
        when(businessMapper.findById(2)).thenReturn(deleted);
        assertThrows(NotFoundException.class, () -> entityLookupSupport.requireActiveBusiness(2));
    }

    @Test
    void shouldReturnFoodOrThrowWhenMissing() {
        Food food = Food.builder().id(10).name("红烧肉").build();
        when(foodMapper.findById(10)).thenReturn(food);
        when(foodMapper.findById(99)).thenReturn(null);

        assertEquals("红烧肉", entityLookupSupport.requireFood(10).getName());
        assertThrows(NotFoundException.class, () -> entityLookupSupport.requireFood(99));
    }
}
