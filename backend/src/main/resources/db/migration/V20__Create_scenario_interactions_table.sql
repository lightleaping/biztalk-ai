-- V20__Create_scenario_interactions_table.sql
-- Idempotent version: 테이블이 이미 존재해도 안전하게 실행
CREATE TABLE IF NOT EXISTS scenario_interactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id VARCHAR(255) NOT NULL,
    stage_id VARCHAR(255) NOT NULL,
    stage_number INT NOT NULL,
    character_message TEXT NOT NULL,
    user_response TEXT NOT NULL,
    ai_feedback TEXT NOT NULL,
    score INT NOT NULL,
    character_states TEXT NOT NULL,
    input_method VARCHAR(50) NOT NULL,
    interaction_time INT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (session_id) REFERENCES scenario_sessions(session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
