package com.iteleme.backend.vo;

import java.time.LocalDateTime;
import java.util.List;

public record PointsVO(long balance, int cost, List<Entry> entries) {
    public record Entry(String type, String reference, int delta,
                        LocalDateTime createdAt, LocalDateTime expiresAt) {}
}
