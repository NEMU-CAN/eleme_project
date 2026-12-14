package com.iteleme.backend.controller;

import com.iteleme.backend.common.Result;
import com.iteleme.backend.constant.UserRole;
import com.iteleme.backend.context.CurrentUserContext;
import com.iteleme.backend.exception.ForbiddenException;
import com.iteleme.backend.service.PointsService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController
@RequestMapping("/points")
@RequiredArgsConstructor
public class PointsController {
    private final PointsService points;

    public record Redemption(@NotNull UUID requestId) {}

    @GetMapping
    public Result overview() {
        return Result.success(points.overview(customer()));
    }

    @PostMapping("/redeem")
    public Result redeem(@Valid @RequestBody Redemption request) {
        points.redeem(customer(), request.requestId());
        return Result.success();
    }

    private int customer() {
        if (CurrentUserContext.role() != UserRole.CUSTOMER) throw new ForbiddenException("仅顾客可使用积分");
        return CurrentUserContext.userId();
    }
}
