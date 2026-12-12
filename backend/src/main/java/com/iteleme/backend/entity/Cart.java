package com.iteleme.backend.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Cart {
    public static final int DEFAULT_QUANTITY = 1;
    public static final int MIN_QUANTITY = 1;

    private Integer id;
    private Integer userId;
    private Integer businessId;
    private Integer foodId;
    private Integer quantity;
}
