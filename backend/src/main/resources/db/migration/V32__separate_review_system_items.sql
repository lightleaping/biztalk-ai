-- Two independent ReviewItem models previously shared review_items despite
-- having incompatible columns. Keep the spaced-repetition model in
-- review_items and give the review-system model its own table.
CREATE TABLE IF NOT EXISTS review_system_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    original_text TEXT NOT NULL,
    user_response TEXT NOT NULL,
    correct_answer TEXT NOT NULL,
    feedback TEXT NOT NULL,
    scenario_context VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_count INT NOT NULL DEFAULT 0,
    is_mastered BOOLEAN NOT NULL DEFAULT FALSE,
    last_reviewed_at TIMESTAMP NULL,
    review_type VARCHAR(50) NOT NULL DEFAULT 'WRONG_ANSWER',
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    priority INT NOT NULL DEFAULT 1,
    ai_feedback_data JSON NULL,
    INDEX idx_review_system_user_id (user_id),
    INDEX idx_review_system_mastered (is_mastered),
    INDEX idx_review_system_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
