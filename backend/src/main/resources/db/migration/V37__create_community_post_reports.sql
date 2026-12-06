CREATE TABLE IF NOT EXISTS community_post_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    reason VARCHAR(50) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_community_post_report_user UNIQUE (post_id, user_id),
    INDEX idx_community_post_reports_post (post_id),
    INDEX idx_community_post_reports_user (user_id)
);
