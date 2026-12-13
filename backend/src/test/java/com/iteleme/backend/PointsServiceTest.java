package com.iteleme.backend;

import com.iteleme.backend.entity.Orders;
import com.iteleme.backend.exception.BadRequestException;
import com.iteleme.backend.service.PointsService;
import com.iteleme.backend.vo.PointsVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:points;MODE=MySQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.sql.init.mode=always", "spring.sql.init.schema-locations=classpath:points.sql",
        "points.rate=1", "points.days=365", "points.cost=10"
})
class PointsServiceTest {
    @Autowired PointsService points;
    @Autowired JdbcTemplate db;

    @BeforeEach
    void reset() {
        db.execute("CREATE TABLE IF NOT EXISTS `user` (id INT PRIMARY KEY)");
        db.update("DELETE FROM point_entry");
        db.update("DELETE FROM `user`");
        db.update("INSERT INTO `user` VALUES (1),(2)");
    }

    private void pay(String ref, String amount) {
        Orders order = new Orders();
        order.setUserId(1);
        order.setOrderNo(ref);
        order.setActualAmount(new BigDecimal(amount));
        points.reward(order);
    }

    @Test
    void spendsSoonestExpiryFirstAndIgnoresDuplicateRequest() {
        pay("A", "12.99");
        pay("B", "6");
        db.update("UPDATE point_entry SET expires_at = DATEADD('DAY', 1, CURRENT_TIMESTAMP) WHERE ref_code='B'");
        UUID id = UUID.randomUUID();
        points.redeem(1, id);
        points.redeem(1, id);
        assertEquals(8, points.overview(1).balance());
        assertEquals(3, points.overview(1).entries().size());
        assertEquals(0, db.queryForObject("SELECT remaining FROM point_entry WHERE ref_code='B'", Integer.class));
        assertEquals(0, points.overview(2).balance());
    }

    @Test
    void onlyUnusedPointsExpireAndInsufficientBalanceIsUnchanged() {
        pay("A", "18");
        points.redeem(1, UUID.randomUUID());
        db.update("UPDATE point_entry SET expires_at = CURRENT_TIMESTAMP WHERE ref_code='A'");
        pay("B", "4");
        assertThrows(BadRequestException.class, () -> points.redeem(1, UUID.randomUUID()));
        PointsVO result = points.overview(1);
        assertEquals(4, result.balance());
        assertEquals(-8, result.entries().stream().filter(e -> e.type().equals("EXPIRE")).findFirst().orElseThrow().delta());
        assertEquals(result.balance(), result.entries().stream().mapToInt(PointsVO.Entry::delta).sum());
    }

    @Test
    void concurrentRedemptionsCannotOverdraw() throws Exception {
        pay("A", "10");
        try (var pool = Executors.newFixedThreadPool(2)) {
            var first = pool.submit(this::tryRedeem);
            var second = pool.submit(this::tryRedeem);
            assertNotEquals(first.get(), second.get());
        }
        assertEquals(0, points.overview(1).balance());
    }

    private boolean tryRedeem() {
        try {
            points.redeem(1, UUID.randomUUID());
            return true;
        } catch (BadRequestException ex) {
            return false;
        }
    }
}
