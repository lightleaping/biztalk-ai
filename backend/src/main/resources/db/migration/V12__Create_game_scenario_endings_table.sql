-- V22__Create_game_scenario_endings_table.sql
CREATE TABLE game_scenario_endings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id VARCHAR(255) NOT NULL,
    ending_type VARCHAR(255) NOT NULL,
    ending_title VARCHAR(255) NOT NULL,
    ending_description TEXT NOT NULL,
    final_score INT NOT NULL,
    character_relationships TEXT NOT NULL,
    achievements TEXT NOT NULL,
    play_time INT NOT NULL,
    is_unlocked BOOLEAN NOT NULL DEFAULT TRUE,
    unlocked_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
