-- V24__fix_database_schema_issues.sql
-- 데이터베이스 스키마 문제 수정 (MySQL 호환)

-- 기존 잘못 생성된 테이블들 삭제 (있다면)
DROP TABLE IF EXISTS insight_data;
DROP TABLE IF EXISTS learning_insights;

-- session 테이블의 scenario_id 컬럼 타입 수정 (안전한 가드 블록)
-- 0) 테이블 이름 정합성 맞추기: 'session' -> 'sessions' (있다면)
SET @has_session  := (
  SELECT COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'session'
);
SET @has_sessions := (
  SELECT COUNT(*) FROM information_schema.TABLES
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sessions'
);

SET @sql := IF(@has_session = 1 AND @has_sessions = 0,
  'RENAME TABLE `session` TO `sessions`',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 1) FK 존재하면 삭제: fk_session_scenario on sessions
SET @has_fk := (
  SELECT COUNT(*)
  FROM information_schema.TABLE_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE()
    AND TABLE_NAME        = 'sessions'
    AND CONSTRAINT_NAME   = 'fk_session_scenario'
    AND CONSTRAINT_TYPE   = 'FOREIGN KEY'
);
SET @sql := IF(@has_fk = 1,
  'ALTER TABLE `sessions` DROP FOREIGN KEY `fk_session_scenario`',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2) scenario_id 컬럼 타입을 VARCHAR에서 BIGINT로 변경 (테이블이 존재할 때만)
SET @sql := IF(@has_sessions = 1 OR @has_session = 1,
  'ALTER TABLE `sessions` MODIFY COLUMN scenario_id BIGINT NOT NULL',
  'SELECT 1'
);
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3) FK 없으면 재생성 (참조키/옵션은 프로젝트 기준에 맞게)
SET @has_fk := (
  SELECT COUNT(*)
  FROM information_schema.REFERENTIAL_CONSTRAINTS
  WHERE CONSTRAINT_SCHEMA = DATABASE()
    AND CONSTRAINT_NAME   = 'fk_session_scenario'
);
SET @sql := IF(@has_fk = 0 AND (@has_sessions = 1 OR @has_session = 1),
  'ALTER TABLE `sessions`
     ADD CONSTRAINT `fk_session_scenario`
     FOREIGN KEY (`scenario_id`)
     REFERENCES `scenario`(`id`)
     ON DELETE CASCADE
     ON UPDATE CASCADE',
  'SELECT 1'
);
PREPARE stmt2 FROM @sql; EXECUTE stmt2; DEALLOCATE PREPARE stmt2;

-- learning_insights 테이블 재생성
CREATE TABLE learning_insights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    insight_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    priority VARCHAR(20) DEFAULT 'medium',
    actionable BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- insight_data 테이블 재생성 (올바른 컬럼명 사용)
CREATE TABLE insight_data (
    insight_id BIGINT NOT NULL,
    data_key VARCHAR(100) NOT NULL,
    data_value VARCHAR(500),
    PRIMARY KEY (insight_id, data_key),
    
    FOREIGN KEY (insight_id) REFERENCES learning_insights(id) ON DELETE CASCADE
);

-- 인덱스 생성 (idempotent - MySQL 호환)
-- learning_insights 테이블의 인덱스들
SET @has_idx := (
  SELECT COUNT(*)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name   = 'learning_insights'
    AND index_name   = 'idx_learning_insights_user_id'
);

SET @sql := IF(@has_idx = 0,
  'CREATE INDEX idx_learning_insights_user_id ON learning_insights(user_id)',
  'SELECT 1'
);
PREPARE stmt3 FROM @sql; EXECUTE stmt3; DEALLOCATE PREPARE stmt3;

SET @has_idx := (
  SELECT COUNT(*)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name   = 'learning_insights'
    AND index_name   = 'idx_learning_insights_created_at'
);

SET @sql := IF(@has_idx = 0,
  'CREATE INDEX idx_learning_insights_created_at ON learning_insights(created_at)',
  'SELECT 1'
);
PREPARE stmt4 FROM @sql; EXECUTE stmt4; DEALLOCATE PREPARE stmt4;

SET @has_idx := (
  SELECT COUNT(*)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name   = 'learning_insights'
    AND index_name   = 'idx_learning_insights_is_read'
);

SET @sql := IF(@has_idx = 0,
  'CREATE INDEX idx_learning_insights_is_read ON learning_insights(is_read)',
  'SELECT 1'
);
PREPARE stmt5 FROM @sql; EXECUTE stmt5; DEALLOCATE PREPARE stmt5;
