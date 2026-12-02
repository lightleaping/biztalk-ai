-- V20__Create_fixed_scenario_progress_table.sql
CREATE TABLE fixed_scenario_progress (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id VARCHAR(255) NOT NULL,
    current_stage INT NOT NULL DEFAULT 0,
    total_stages INT NOT NULL,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    best_score INT NOT NULL DEFAULT 0,
    attempt_count INT NOT NULL DEFAULT 0,
    last_attempt_at TIMESTAMP NULL,
    completed_at TIMESTAMP NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
