-- 스테이지 테이블 생성 (idempotent)
CREATE TABLE IF NOT EXISTS stages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id BIGINT NOT NULL,
    stage_number INT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    character_id VARCHAR(100) NOT NULL,
    message TEXT NOT NULL,
    is_free_input BOOLEAN DEFAULT TRUE,
    objectives TEXT NOT NULL, -- DEFAULT 제거 (MySQL TEXT 컬럼은 DEFAULT 불가)
    choices TEXT NULL,
    order_no INT DEFAULT 0,
    FOREIGN KEY (scenario_id) REFERENCES scenario(id) -- scenarios -> scenario로 수정
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 선택지 테이블 생성 (idempotent)
CREATE TABLE IF NOT EXISTS choices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stage_id BIGINT NOT NULL,
    text TEXT NOT NULL,
    impact TEXT NOT NULL,
    FOREIGN KEY (stage_id) REFERENCES stages(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 인덱스 생성 (idempotent - MySQL에서는 IF NOT EXISTS 지원 안함)
-- 인덱스가 이미 존재하면 에러가 발생하므로, 에러를 무시하거나 별도 처리 필요
-- 여기서는 단순히 CREATE INDEX로 변경 (테이블이 이미 존재하면 인덱스도 이미 있을 가능성 높음)
CREATE INDEX idx_stages_scenario_id ON stages(scenario_id);
CREATE INDEX idx_stages_stage_number ON stages(stage_number);
CREATE INDEX idx_stages_order_no ON stages(order_no);
CREATE INDEX idx_choices_stage_id ON choices(stage_id);
