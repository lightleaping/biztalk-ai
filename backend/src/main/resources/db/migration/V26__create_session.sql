-- V26__create_session.sql
-- Session과 SessionTurn 엔티티를 위한 테이블 생성

-- session 테이블 생성 (백틱으로 감싸서 키워드 충돌 방지)
CREATE TABLE IF NOT EXISTS `session` (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    scenario_id BIGINT NOT NULL,
    current_stage_id BIGINT NULL,
    score INT NOT NULL DEFAULT 0,
    final_score DOUBLE NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'active',
    mode VARCHAR(50) NOT NULL DEFAULT 'instant',
    duration INT NULL,
    has_hidden_choice BOOLEAN DEFAULT FALSE,
    is_completed BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 외래키 제약조건
    CONSTRAINT fk_session_scenario_v26
        FOREIGN KEY (scenario_id) REFERENCES scenario(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    
    -- 인덱스
    KEY idx_session_user_id (user_id),
    KEY idx_session_scenario_id (scenario_id),
    KEY idx_session_status (status),
    KEY idx_session_mode (mode)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- session_turn 테이블 생성
CREATE TABLE IF NOT EXISTS session_turn (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    stage_id BIGINT NOT NULL,
    turn_number INT NOT NULL DEFAULT 1,
    choice_id BIGINT NULL,
    user_input TEXT NULL,
    turn_type VARCHAR(50) NOT NULL DEFAULT 'text',
    score_delta INT NOT NULL DEFAULT 0,
    feedback TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    
    -- 외래키 제약조건
    CONSTRAINT fk_session_turn_session
        FOREIGN KEY (session_id) REFERENCES `session`(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    
    -- 인덱스
    KEY idx_session_turn_session_id (session_id),
    KEY idx_session_turn_stage_id (stage_id),
    KEY idx_session_turn_turn_number (turn_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
