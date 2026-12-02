-- V25__create_scenario_stage.sql
-- ScenarioStage 엔티티를 위한 테이블 생성

-- scenario_stage 테이블 생성
CREATE TABLE IF NOT EXISTS scenario_stage (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id BIGINT NOT NULL,
    name VARCHAR(150) NOT NULL,
    content TEXT NOT NULL,
    order_no INT NOT NULL,
    is_terminal BOOLEAN DEFAULT FALSE,
    audio_url VARCHAR(500) NULL,
    created_at TIMESTAMP NULL,
    updated_at TIMESTAMP NULL,
    
    -- 외래키 제약조건
    CONSTRAINT fk_scenario_stage_scenario
        FOREIGN KEY (scenario_id) REFERENCES scenario(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    
    -- 인덱스 (엔티티에서 정의된 인덱스)
    KEY idx_scenario_stage_scenario (scenario_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
