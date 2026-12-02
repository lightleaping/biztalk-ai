-- Legacy session tables may not exist on a fresh install; V26 creates the
-- complete schema later. Only upgrade them here when they already exist.
SET @session_upgrade = (
    SELECT IF(
        COUNT(*) > 0,
        'ALTER TABLE `session` ADD COLUMN final_score DOUBLE NULL, ADD COLUMN status VARCHAR(50) DEFAULT ''active'', ADD COLUMN mode VARCHAR(50) DEFAULT ''instant'', ADD COLUMN duration INT NULL, ADD COLUMN has_hidden_choice BOOLEAN DEFAULT FALSE',
        'SELECT ''session table not present; V26 will create it'' AS message'
    )
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'session'
);
PREPARE session_upgrade_stmt FROM @session_upgrade;
EXECUTE session_upgrade_stmt;
DEALLOCATE PREPARE session_upgrade_stmt;

SET @session_turn_upgrade = (
    SELECT IF(
        COUNT(*) > 0,
        'ALTER TABLE session_turn ADD COLUMN turn_number INT DEFAULT 1, ADD COLUMN turn_type VARCHAR(50) DEFAULT ''text'', ADD COLUMN feedback TEXT NULL',
        'SELECT ''session_turn table not present; V26 will create it'' AS message'
    )
    FROM INFORMATION_SCHEMA.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'session_turn'
);
PREPARE session_turn_upgrade_stmt FROM @session_turn_upgrade;
EXECUTE session_turn_upgrade_stmt;
DEALLOCATE PREPARE session_turn_upgrade_stmt;
