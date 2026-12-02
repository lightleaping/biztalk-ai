-- V17__Create_scenario_sessions_table.sql

-- 테이블 존재 시 건너뛰기
SET @tbl_exists := (
  SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'scenario_sessions'
);

SET @ddl := IF(
  @tbl_exists = 0,
  'CREATE TABLE scenario_sessions (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     user_id BIGINT NOT NULL,
     session_id VARCHAR(255) NOT NULL UNIQUE,
     scenario_type VARCHAR(50) NOT NULL,
     scenario_id VARCHAR(255) NOT NULL,
     title VARCHAR(255) NOT NULL,
     description TEXT NOT NULL,
     difficulty VARCHAR(50) NOT NULL,
     scenario_content TEXT NOT NULL,
     current_stage INT NOT NULL DEFAULT 0,
     total_stages INT NOT NULL,
     -- ❗ JSON/TEXT/BLOB에는 DEFAULT 금지
     game_state TEXT NULL,
     character_states TEXT NULL,
     total_score INT NOT NULL DEFAULT 0,
     play_time INT NOT NULL DEFAULT 0,
     is_completed BOOLEAN NOT NULL DEFAULT FALSE,
     is_active BOOLEAN NOT NULL DEFAULT TRUE,
     created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
     last_played_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
     completed_at TIMESTAMP NULL
   ) ENGINE=InnoDB
     DEFAULT CHARSET=utf8mb4
     COLLATE=utf8mb4_0900_ai_ci',
  'DO 0'
);
PREPARE s1 FROM @ddl; EXECUTE s1; DEALLOCATE PREPARE s1;

-- (선택) 초기값을 빈 오브젝트로 채우고 NOT NULL로 강화하고 싶다면:
SET @do_backfill := IF(@tbl_exists = 0, 1, 0);

SET @upd := IF(
  @do_backfill = 1,
  'UPDATE scenario_sessions SET game_state = ''{}'', character_states = ''{}'' WHERE game_state IS NULL OR character_states IS NULL',
  'DO 0'
);
PREPARE s2 FROM @upd; EXECUTE s2; DEALLOCATE PREPARE s2;

SET @alter := IF(
  @do_backfill = 1,
  'ALTER TABLE scenario_sessions MODIFY game_state TEXT NOT NULL, MODIFY character_states TEXT NOT NULL',
  'DO 0'
);
PREPARE s3 FROM @alter; EXECUTE s3; DEALLOCATE PREPARE s3;
