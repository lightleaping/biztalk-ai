-- 복습 큐 관련 테이블 생성

-- 복습 항목 테이블
CREATE TABLE IF NOT EXISTS review_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    original_text TEXT NOT NULL,
    user_response TEXT NOT NULL,
    correct_answer TEXT NOT NULL,
    feedback TEXT NOT NULL,
    scenario_context VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    review_count INT NOT NULL DEFAULT 0,
    is_mastered BOOLEAN NOT NULL DEFAULT FALSE,
    last_reviewed_at TIMESTAMP NULL,
    review_type VARCHAR(50) NOT NULL DEFAULT 'WRONG_ANSWER',
    difficulty VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    priority INT NOT NULL DEFAULT 1,
    ai_feedback_data JSON,
    INDEX idx_review_user_id (user_id),
    INDEX idx_review_mastered (is_mastered),
    INDEX idx_review_priority (priority),
    INDEX idx_review_created_at (created_at),
    INDEX idx_review_last_reviewed (last_reviewed_at)
);

-- 복습 항목의 Key Phrase 테이블
CREATE TABLE IF NOT EXISTS review_key_phrases (
    review_item_id BIGINT NOT NULL,
    key_phrase VARCHAR(255) NOT NULL,
    PRIMARY KEY (review_item_id, key_phrase),
    FOREIGN KEY (review_item_id) REFERENCES review_item(id) ON DELETE CASCADE
);

-- 복습 통계 테이블 (선택사항 - 성능 최적화용)
CREATE TABLE IF NOT EXISTS review_stats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    total_items INT NOT NULL DEFAULT 0,
    mastered_items INT NOT NULL DEFAULT 0,
    pending_items INT NOT NULL DEFAULT 0,
    streak_days INT NOT NULL DEFAULT 0,
    last_review_date DATE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_stats (user_id),
    INDEX idx_stats_user_id (user_id)
);

-- 복습 히스토리 테이블 (선택사항 - 상세 추적용)
CREATE TABLE IF NOT EXISTS review_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    review_item_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    action_type VARCHAR(50) NOT NULL, -- 'ADDED', 'REVIEWED', 'MASTERED', 'RESET'
    action_data JSON,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (review_item_id) REFERENCES review_item(id) ON DELETE CASCADE,
    INDEX idx_history_user_id (user_id),
    INDEX idx_history_review_item_id (review_item_id),
    INDEX idx_history_created_at (created_at)
);
