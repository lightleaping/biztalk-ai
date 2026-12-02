-- V16__Create_user_badges_table.sql
CREATE TABLE user_badges (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    badge_id BIGINT NOT NULL,
    earned_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    is_displayed BOOLEAN NOT NULL DEFAULT TRUE,
    FOREIGN KEY (badge_id) REFERENCES badges(id)
);
