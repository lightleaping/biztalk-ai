-- review_sessions was originally created by V8 with legacy required columns.
-- The current ReviewSession entity uses the newer V13 fields, so legacy columns
-- must be safely populated by MySQL when Hibernate inserts a session.
ALTER TABLE review_sessions
    MODIFY COLUMN session_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    MODIFY COLUMN reviewed_items INT NOT NULL DEFAULT 0,
    MODIFY COLUMN average_score DOUBLE NOT NULL DEFAULT 0.0,
    MODIFY COLUMN duration INT NOT NULL DEFAULT 0,
    MODIFY COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;
