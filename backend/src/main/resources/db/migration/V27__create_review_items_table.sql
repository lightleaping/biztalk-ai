-- V27__create_review_items_table.sql
-- ReviewItem 엔티티를 위한 review_items 테이블 생성 (domain.model 패키지용)

-- 0) 안전장치: 같은 스키마/엔진/콜레이션 강제
SET @OLD_FOREIGN_KEY_CHECKS = @@FOREIGN_KEY_CHECKS;
SET FOREIGN_KEY_CHECKS = 0;

-- 1) 부모 테이블들 먼저 생성 (외래키 참조를 위해)
-- review_content 테이블 생성
CREATE TABLE IF NOT EXISTS review_content (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    question TEXT NOT NULL,
    context TEXT NOT NULL,
    original_text TEXT NOT NULL,
    corrected_text TEXT NOT NULL,
    explanation TEXT NOT NULL,
    audio_url VARCHAR(500) NULL,
    difficulty VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 인덱스
    KEY idx_review_content_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- review_examples 테이블 생성
CREATE TABLE IF NOT EXISTS review_examples (
    content_id BIGINT NOT NULL,
    example VARCHAR(500) NOT NULL,
    PRIMARY KEY (content_id, example),
    FOREIGN KEY (content_id) REFERENCES review_content(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- spaced_repetition 테이블 생성 (review_items가 참조하므로 먼저 생성)
CREATE TABLE IF NOT EXISTS spaced_repetition (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    interval_days INT NOT NULL,
    ease_factor DOUBLE NOT NULL,
    repetitions INT NOT NULL DEFAULT 0,
    last_performance VARCHAR(50) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 인덱스
    KEY idx_spaced_repetition_interval (interval_days),
    KEY idx_spaced_repetition_ease_factor (ease_factor)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 2) 자식 테이블들 생성 (외래키 참조)
-- review_item 테이블 생성 (ReviewItem 엔티티에 맞춤)
CREATE TABLE IF NOT EXISTS review_item (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id VARCHAR(255) NOT NULL,
    stage_id VARCHAR(255) NOT NULL,
    original_text TEXT NOT NULL,
    corrected_text TEXT NOT NULL,
    explanation TEXT NOT NULL,
    item_type VARCHAR(50) NOT NULL,
    key_phrases TEXT NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    score INT NOT NULL,
    is_reviewed BOOLEAN NOT NULL DEFAULT FALSE,
    review_count INT NOT NULL DEFAULT 0,
    last_reviewed_at TIMESTAMP NULL,
    next_review_at TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- 인덱스
    KEY idx_review_item_user_id (user_id),
    KEY idx_review_item_scenario_id (scenario_id),
    KEY idx_review_item_stage_id (stage_id),
    KEY idx_review_item_item_type (item_type),
    KEY idx_review_item_difficulty (difficulty),
    KEY idx_review_item_next_review_at (next_review_at),
    KEY idx_review_item_is_reviewed (is_reviewed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- review_sessions 테이블 생성
CREATE TABLE IF NOT EXISTS review_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    total_items INT NOT NULL,
    reviewed_items INT NOT NULL DEFAULT 0,
    correct_answers INT NOT NULL DEFAULT 0,
    average_score DOUBLE NOT NULL DEFAULT 0.0,
    duration INT NOT NULL DEFAULT 0,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 인덱스
    KEY idx_review_sessions_user_id (user_id),
    KEY idx_review_sessions_session_date (session_date),
    KEY idx_review_sessions_is_completed (is_completed)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- review_session_items 테이블 생성
CREATE TABLE IF NOT EXISTS review_session_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    review_session_id BIGINT NULL,
    review_item_id BIGINT NOT NULL,
    user_answer TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    time_spent INT NOT NULL,
    score INT NOT NULL,
    feedback TEXT NOT NULL,
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- 외래키 제약조건
    CONSTRAINT fk_review_session_items_session
        FOREIGN KEY (review_session_id) REFERENCES review_sessions(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    
    -- 인덱스
    KEY idx_review_session_items_session_id (review_session_id),
    KEY idx_review_session_items_review_item_id (review_item_id),
    KEY idx_review_session_items_timestamp (timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- review_statistics 테이블 생성
CREATE TABLE IF NOT EXISTS review_statistics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    pending_reviews INT NOT NULL DEFAULT 0,
    due_reviews INT NOT NULL DEFAULT 0,
    total_items INT NOT NULL DEFAULT 0,
    average_score DOUBLE NOT NULL DEFAULT 0.0,
    streak INT NOT NULL DEFAULT 0,
    improvement_rate DOUBLE NOT NULL DEFAULT 0.0,
    next_review_schedule TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 인덱스
    KEY idx_review_statistics_user_id (user_id),
    KEY idx_review_statistics_next_review_schedule (next_review_schedule)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- review_weak_areas 테이블 생성
CREATE TABLE IF NOT EXISTS review_weak_areas (
    statistics_id BIGINT NOT NULL,
    weak_area VARCHAR(255) NOT NULL,
    PRIMARY KEY (statistics_id, weak_area),
    FOREIGN KEY (statistics_id) REFERENCES review_statistics(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 3) 외래키 체크 복원
SET FOREIGN_KEY_CHECKS = @OLD_FOREIGN_KEY_CHECKS;
