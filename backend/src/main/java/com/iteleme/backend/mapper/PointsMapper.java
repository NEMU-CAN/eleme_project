package com.iteleme.backend.mapper;

import com.iteleme.backend.entity.PointEntry;
import org.apache.ibatis.annotations.*;
import java.time.LocalDateTime;
import java.util.List;

public interface PointsMapper {
    @Insert("""
        INSERT INTO point_entry (user_id, kind, ref_code, delta, remaining, created_at, expires_at)
        VALUES (#{user}, #{entry.kind}, #{entry.refCode}, #{entry.delta}, #{entry.remaining},
                #{entry.createdAt}, #{entry.expiresAt})
        """)
    void insert(@Param("user") int user, @Param("entry") PointEntry entry);

    @Select("""
        SELECT id, kind, ref_code, delta, remaining, created_at, expires_at
        FROM point_entry WHERE user_id = #{user} ORDER BY id DESC
        """)
    List<PointEntry> history(int user);

    @Select("SELECT id FROM `user` WHERE id = #{user} FOR UPDATE")
    int lockUser(int user);

    @Select("""
        SELECT count(*) FROM point_entry WHERE user_id = #{user}
        AND kind = 'REDEEM' AND ref_code = #{ref}
        """)
    int redeemed(@Param("user") int user, @Param("ref") String ref);

    @Select("""
        SELECT id, kind, ref_code, delta, remaining, created_at, expires_at
        FROM point_entry WHERE user_id = #{user} AND remaining > 0 AND expires_at > #{now}
        ORDER BY expires_at, id FOR UPDATE
        """)
    List<PointEntry> available(@Param("user") int user, @Param("now") LocalDateTime now);

    @Update("UPDATE point_entry SET remaining = remaining - #{amount} WHERE id = #{id} AND remaining >= #{amount}")
    int deduct(@Param("id") long id, @Param("amount") int amount);
}
