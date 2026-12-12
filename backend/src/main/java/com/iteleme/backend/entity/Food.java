package com.iteleme.backend.entity;

import com.iteleme.backend.constant.FoodStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Food {
    public static final int DEFAULT_STOCK = 0;
    public static final int INITIAL_RESERVED_STOCK = 0;

    private Integer id;
    private String name;
    private String description;
    private String image;
    private BigDecimal price;
    private Integer businessId;
    private Integer stock;
    private Integer reservedStock;
    private FoodStatus status;
}
