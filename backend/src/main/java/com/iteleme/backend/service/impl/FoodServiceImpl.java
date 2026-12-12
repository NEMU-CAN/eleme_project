package com.iteleme.backend.service.impl;

import com.iteleme.backend.constant.CommonConstants;
import com.iteleme.backend.constant.FoodStatus;
import com.iteleme.backend.dto.FoodSaveRequest;
import com.iteleme.backend.dto.FoodStatusRequest;
import com.iteleme.backend.entity.Food;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.mapper.FoodMapper;
import com.iteleme.backend.service.AccessService;
import com.iteleme.backend.service.FoodService;
import com.iteleme.backend.service.support.EntityLookupSupport;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class FoodServiceImpl implements FoodService {
    private final FoodMapper foodMapper;
    private final AccessService accessService;
    private final EntityLookupSupport entityLookupSupport;

    @Override
    public List<Food> list(Integer businessId, FoodStatus status, String keyword) {
        return foodMapper.list(businessId, status, keyword);
    }

    @Override
    public Food get(Integer id) {
        return entityLookupSupport.requireFood(id);
    }

    @Override
    @Transactional
    public Food create(FoodSaveRequest request) {
        entityLookupSupport.requireActiveBusiness(request.businessId());
        accessService.ensureBusinessOwner(request.businessId());

        Food food = Food.builder()
                .id(foodMapper.nextId())
                .name(request.name())
                .description(request.description())
                .image(request.image())
                .price(request.price())
                .businessId(request.businessId())
                .stock(request.stock() == null ? CommonConstants.DEFAULT_STOCK : request.stock())
                .reservedStock(CommonConstants.INITIAL_RESERVED_STOCK)
                .status(request.status() == null ? FoodStatus.ONLINE : request.status())
                .build();
        foodMapper.insert(food);
        return food;
    }

    @Override
    @Transactional
    public Food update(Integer id, FoodSaveRequest request) {
        Food food = entityLookupSupport.requireFood(id);
        accessService.ensureBusinessOwner(food.getBusinessId());
        if (request.businessId() != null && !request.businessId().equals(food.getBusinessId())) {
            throw new BadRequestException("不允许修改商品所属商家");
        }

        food.setName(StringUtils.hasText(request.name()) ? request.name() : food.getName());
        food.setDescription(request.description() != null ? request.description() : food.getDescription());
        food.setImage(request.image() != null ? request.image() : food.getImage());
        food.setPrice(request.price() != null ? request.price() : food.getPrice());
        int nextStock = request.stock() != null ? request.stock() : food.getStock();
        if (nextStock < food.getReservedStock()) {
            throw new BadRequestException("库存不能小于已预占库存");
        }
        food.setStock(nextStock);
        food.setStatus(request.status() != null ? request.status() : food.getStatus());

        foodMapper.update(food);
        return food;
    }

    @Override
    @Transactional
    public void status(Integer id, FoodStatusRequest request) {
        Food food = entityLookupSupport.requireFood(id);
        accessService.ensureBusinessOwner(food.getBusinessId());
        foodMapper.updateStatus(id, request.status());
    }
}
