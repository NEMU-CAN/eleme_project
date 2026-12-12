package com.iteleme.backend.entity;

import com.iteleme.backend.constant.GenderType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryAddress {
    public static final int NOT_DELETED = 0;

    private Integer id;
    private Integer userId;
    private String address;
    private String contactName;
    private String contactTel;
    private GenderType contactGender;
    private Integer isDeleted;
}
