package com.iteleme.backend.entity;

import java.time.LocalDateTime;

public record PointEntry(long id, String kind, String refCode, int delta, int remaining,
                         LocalDateTime createdAt, LocalDateTime expiresAt) {}
