package com.iteleme.backend.service.support;

import com.iteleme.backend.constant.BusinessStatus;
import com.iteleme.backend.entity.Business;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.exception.NotFoundException;
import com.iteleme.backend.mapper.BusinessMapper;
import com.iteleme.backend.mapper.FoodMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 公共实体查找与存在性校验支持类，消除跨 Service 重复的加载与判空逻辑。
 */
@Component
@RequiredArgsConstructor
public class EntityLookupSupport {
    private final BusinessMapper businessMapper;
    private final FoodMapper foodMapper;

    public Business requireActiveBusiness(Integer businessId) {
        Business business = businessMapper.findById(businessId);
        if (business == null || BusinessStatus.DELETED == business.getStatus()) {
            throw new NotFoundException("商家不存在");
        }
        return business;
    }

    public Food requireFood(Integer foodId) {
        Food food = foodMapper.findById(foodId);
        if (food == null) {
            throw new NotFoundException("商品不存在");
        }
        return food;
    }
}
