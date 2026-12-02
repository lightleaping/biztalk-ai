-- V6__rename_badges_condition_to_criteria.sql
-- MySQL 예약어 'condition'을 'criteria'로 변경 (idempotent)

-- 컬럼이 존재할 때만 rename 실행
SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'ALTER TABLE badges CHANGE COLUMN `condition` criteria TEXT NOT NULL;',
        'SELECT "Column condition does not exist, skipping rename" as message;'
    )
    FROM INFORMATION_SCHEMA.COLUMNS 
    WHERE TABLE_SCHEMA = DATABASE() 
    AND TABLE_NAME = 'badges' 
    AND COLUMN_NAME = 'condition'
);

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
