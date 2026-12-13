package com.iteleme.backend.service;

import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.entity.PointEntry;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.mapper.PointsMapper;
import com.iteleme.backend.vo.PointsVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.UUID;

@Service
public class PointsService {
    private final PointsMapper mapper;
    private final BigDecimal rate;
    private final int days;
    private final int cost;

    public PointsService(PointsMapper mapper, @Value("${points.rate:1}") BigDecimal rate,
                         @Value("${points.days:365}") int days, @Value("${points.cost:10}") int cost) {
        if (rate.signum() < 0 || days < 1 || cost < 1) {
            throw new IllegalArgumentException("积分比例不能为负，有效期和兑换价格必须为正");
        }
        this.mapper = mapper;
        this.rate = rate;
        this.days = days;
        this.cost = cost;
    }

    // 仅由成功的 UNPAID -> PAID 状态更新触发，跟随订单事务一起提交。
    @Transactional
    public void reward(Orders order) {
        int amount = order.getActualAmount().multiply(rate).setScale(0, java.math.RoundingMode.DOWN).intValueExact();
        if (amount <= 0) return;
        LocalDateTime now = LocalDateTime.now();
        mapper.insert(order.getUserId(), new PointEntry(0, "ORDER", order.getOrderNo(), amount,
                amount, now, now.plusDays(days)));
    }

    public PointsVO overview(int user) {
        var history = mapper.history(user);
        LocalDateTime now = LocalDateTime.now();
        var entries = new ArrayList<PointsVO.Entry>();
        long balance = 0;
        for (PointEntry row : history) {
            entries.add(new PointsVO.Entry(row.kind(), row.refCode(), row.delta(), row.createdAt(), row.expiresAt()));
            if (row.remaining() == 0) continue;
            if (row.expiresAt().isAfter(now)) {
                balance += row.remaining();
            } else {
                // 过期后批次不可再扣减，直接用剩余数量还原失效明细，无需定时任务。
                entries.add(new PointsVO.Entry("EXPIRE", row.refCode(), -row.remaining(), row.expiresAt(), null));
            }
        }
        entries.sort(Comparator.comparing(PointsVO.Entry::createdAt).reversed());
        return new PointsVO(balance, cost, entries);
    }

    @Transactional
    public void redeem(int user, UUID requestId) {
        mapper.lockUser(user);
        String ref = requestId.toString();
        if (mapper.redeemed(user, ref) > 0) return;
        LocalDateTime now = LocalDateTime.now();
        var batches = mapper.available(user, now);
        if (batches.stream().mapToLong(PointEntry::remaining).sum() < cost) {
            throw new BadRequestException("可用积分不足");
        }
        int left = cost;
        for (PointEntry batch : batches) {
            int used = Math.min(left, batch.remaining());
            if (mapper.deduct(batch.id(), used) != 1) throw new IllegalStateException("积分批次扣减失败");
            left -= used;
            if (left == 0) break;
        }
        mapper.insert(user, new PointEntry(0, "REDEEM", ref, -cost, 0, now, null));
    }
}
