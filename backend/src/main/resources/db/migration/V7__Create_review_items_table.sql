-- V7__Create_review_items_table.sql

-- 이미 테이블이 있으면 건너뛰기(재실행/다중 환경 대비)
SET @tbl_exists := (
  SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'review_items'
);

SET @ddl := IF(
  @tbl_exists = 0,
  'CREATE TABLE review_items (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     user_id BIGINT NOT NULL,
     scenario_id VARCHAR(255) NOT NULL,
     stage_id VARCHAR(255) NOT NULL,
     original_text TEXT NOT NULL,
     corrected_text TEXT NOT NULL,
     explanation TEXT NOT NULL,
     item_type VARCHAR(50) NOT NULL,
     -- ❗ TEXT에는 DEFAULT 지정하지 말 것
     key_phrases TEXT NULL,
     difficulty VARCHAR(50) NOT NULL,
     score INT NOT NULL,
     is_reviewed BOOLEAN NOT NULL DEFAULT FALSE,
     review_count INT NOT NULL DEFAULT 0,
     last_reviewed_at TIMESTAMP NULL,
     next_review_at TIMESTAMP NOT NULL,
     created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
   ) ENGINE=InnoDB
     DEFAULT CHARSET=utf8mb4
     COLLATE=utf8mb4_0900_ai_ci',
  'DO 0'
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- (선택) NULL인 경우 빈 문자열로 백필하고 NOT NULL로 강화하고 싶다면:
-- 테이블이 존재할 때만 수행
SET @do_backfill := IF(@tbl_exists = 0, 1, 0);

SET @upd := IF(
  @do_backfill = 1,
  'UPDATE review_items SET key_phrases = '''' WHERE key_phrases IS NULL',
  'DO 0'
);
PREPARE stmt2 FROM @upd; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

SET @alter := IF(
  @do_backfill = 1,
  'ALTER TABLE review_items MODIFY key_phrases TEXT NOT NULL',
  'DO 0'
);
PREPARE stmt3 FROM @alter; EXECUTE stmt3; DEALLOCATE PREPARE stmt3;
