-- V18__Create_review_sessions_table.sql
CREATE TABLE review_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_date TIMESTAMP NOT NULL,
    total_items INT NOT NULL,
    reviewed_items INT NOT NULL DEFAULT 0,
    correct_answers INT NOT NULL DEFAULT 0,
    average_score DOUBLE NOT NULL DEFAULT 0.0,
    duration INT NOT NULL DEFAULT 0,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
