CREATE TABLE IF NOT EXISTS point_entry (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    kind VARCHAR(16) NOT NULL,
    ref_code VARCHAR(64) NOT NULL,
    delta INT NOT NULL,
    remaining INT NOT NULL,
    created_at DATETIME(6) NOT NULL,
    expires_at DATETIME(6),
    UNIQUE KEY uq_point_event (user_id, kind, ref_code),
    KEY ix_point_spend (user_id, expires_at, id),
    CHECK (remaining >= 0 AND ((kind = 'ORDER' AND delta > 0 AND remaining <= delta AND expires_at IS NOT NULL)
        OR (kind = 'REDEEM' AND delta < 0 AND remaining = 0 AND expires_at IS NULL)))
) ENGINE=InnoDB;
