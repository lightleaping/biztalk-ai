-- V28: Fix users table - remove 'password' column if it exists
-- Code uses 'password_hash' (mapped from passwordHash field)
-- But database may have both 'password' and 'password_hash' columns
-- We need to keep only 'password_hash'

-- First, check if both columns exist
-- If 'password' column exists and is NOT NULL without default, make it nullable or drop it

-- Drop 'password' column if it exists (safe to drop since code doesn't use it)
SET @dbname = DATABASE();
SET @tablename = 'users';
SET @columnname = 'password';

-- Check if column exists and drop it
SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        CONCAT('ALTER TABLE ', @tablename, ' DROP COLUMN ', @columnname),
        'SELECT 1 AS "password column does not exist"'
    )
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = @dbname
      AND TABLE_NAME = @tablename
      AND COLUMN_NAME = @columnname
);

PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

