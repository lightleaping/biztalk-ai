-- V19__Create_fixed_scenarios_table.sql
CREATE TABLE fixed_scenarios (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id VARCHAR(255) NOT NULL UNIQUE,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    difficulty VARCHAR(50) NOT NULL,
    estimated_duration INT NOT NULL,
    category VARCHAR(50) NOT NULL,
    content TEXT NOT NULL,
    objectives TEXT NOT NULL,
    key_phrases TEXT NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
