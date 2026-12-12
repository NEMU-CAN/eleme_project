package com.iteleme.backend.constant;

/**
 * 通用业务常量，避免代码中直接出现魔法值。
 */
public final class CommonConstants {
    public static final int USER_STATUS_ACTIVE = 0;
    public static final int NOT_DELETED = 0;
    public static final int DEFAULT_STOCK = 0;
    public static final int INITIAL_RESERVED_STOCK = 0;
    public static final int DEFAULT_CART_QUANTITY = 1;
    public static final int MIN_CART_QUANTITY = 1;
    public static final int DEFAULT_PAGE = 1;
    public static final int DEFAULT_PAGE_SIZE = 10;

    private CommonConstants() {
    }
}
