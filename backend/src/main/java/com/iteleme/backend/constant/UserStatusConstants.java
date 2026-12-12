package com.iteleme.backend.constant;

/**
 * 用户账号状态常量（按领域独立维护，避免通用常量大杂烩）。
 */
public final class UserStatusConstants {
    /** 正常可用状态 */
    public static final int ACTIVE = 0;
    /** 禁用或已注销（软删除）状态 */
    public static final int DISABLED = -1;

    private UserStatusConstants() {
    }

    public static boolean isActive(Integer status) {
        return status != null && status == ACTIVE;
    }
}
