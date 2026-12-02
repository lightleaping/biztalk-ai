-- V21__Create_game_scenario_saves_table.sql
CREATE TABLE game_scenario_saves (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id VARCHAR(255) NOT NULL,
    save_name VARCHAR(255) NOT NULL,
    current_stage INT NOT NULL,
    game_state TEXT NOT NULL,
    character_states TEXT NOT NULL,
    unlocked_choices TEXT NOT NULL,
    hidden_responses TEXT NOT NULL,
    total_score INT NOT NULL DEFAULT 0,
    play_time INT NOT NULL DEFAULT 0,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    ending_type VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    last_played_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
