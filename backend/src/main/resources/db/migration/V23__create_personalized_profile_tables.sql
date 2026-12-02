-- V13__create_personalized_profile_tables.sql
-- 개인화된 사용자 프로필 및 관련 테이블 생성

-- 개인화된 프로필 테이블
CREATE TABLE personalized_profiles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    level INT NOT NULL DEFAULT 1,
    points INT NOT NULL DEFAULT 0,
    bio VARCHAR(500),
    
    -- 학습 관련
    learning_style VARCHAR(50) DEFAULT 'mixed',
    preferred_difficulty VARCHAR(50) DEFAULT 'intermediate',
    
    -- 비즈니스 관련
    business_role VARCHAR(100) DEFAULT 'general',
    industry VARCHAR(100) DEFAULT 'technology',
    work_experience INT DEFAULT 0,
    native_language VARCHAR(10) DEFAULT 'ko',
    
    -- 학습 패턴
    study_time VARCHAR(20) DEFAULT 'evening',
    session_length INT DEFAULT 15,
    frequency VARCHAR(20) DEFAULT 'daily',
    
    -- 성과 데이터
    total_sessions INT DEFAULT 0,
    completed_sessions INT DEFAULT 0,
    average_score DOUBLE DEFAULT 0.0,
    current_streak INT DEFAULT 0,
    longest_streak INT DEFAULT 0,
    last_study_date DATETIME,
    
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 학습 목표 테이블
CREATE TABLE learning_goals (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    goal VARCHAR(200) NOT NULL,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 약점 영역 테이블
CREATE TABLE weak_areas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    area VARCHAR(100) NOT NULL,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 강점 영역 테이블
CREATE TABLE strong_areas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    area VARCHAR(100) NOT NULL,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 관심사 테이블
CREATE TABLE interests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    interest VARCHAR(100) NOT NULL,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 캐릭터 선호도 테이블
CREATE TABLE character_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    character_type VARCHAR(50) NOT NULL,
    preference_score INT NOT NULL DEFAULT 0,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 시나리오 선호도 테이블
CREATE TABLE scenario_preferences (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    profile_id BIGINT NOT NULL,
    scenario_type VARCHAR(50) NOT NULL,
    preference_score INT NOT NULL DEFAULT 0,
    
    FOREIGN KEY (profile_id) REFERENCES personalized_profiles(id) ON DELETE CASCADE
);

-- 성과 데이터 테이블
CREATE TABLE performance_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    session_id VARCHAR(100),
    scenario_type VARCHAR(50),
    score INT NOT NULL,
    duration INT NOT NULL, -- in minutes
    difficulty VARCHAR(50),
    completed_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 스킬 점수 테이블
CREATE TABLE skill_scores (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    performance_id BIGINT NOT NULL,
    skill VARCHAR(50) NOT NULL,
    score INT NOT NULL,
    
    FOREIGN KEY (performance_id) REFERENCES performance_data(id) ON DELETE CASCADE
);

-- 개선 영역 테이블
CREATE TABLE improvement_areas (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    performance_id BIGINT NOT NULL,
    area VARCHAR(100) NOT NULL,
    
    FOREIGN KEY (performance_id) REFERENCES performance_data(id) ON DELETE CASCADE
);

-- 학습 인사이트 테이블
CREATE TABLE learning_insights (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    insight_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description TEXT,
    priority VARCHAR(20) DEFAULT 'medium',
    actionable BOOLEAN DEFAULT TRUE,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    is_read BOOLEAN DEFAULT FALSE,
    
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- 인사이트 데이터 테이블
CREATE TABLE insight_data (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    insight_id BIGINT NOT NULL,
    data_key VARCHAR(100) NOT NULL,
    data_value VARCHAR(500),
    
    FOREIGN KEY (insight_id) REFERENCES learning_insights(id) ON DELETE CASCADE
);

-- 인덱스 생성
CREATE INDEX idx_personalized_profiles_user_id ON personalized_profiles(user_id);
CREATE INDEX idx_performance_data_user_id ON performance_data(user_id);
CREATE INDEX idx_performance_data_completed_at ON performance_data(completed_at);
CREATE INDEX idx_learning_insights_user_id ON learning_insights(user_id);
CREATE INDEX idx_learning_insights_created_at ON learning_insights(created_at);
CREATE INDEX idx_learning_insights_is_read ON learning_insights(is_read);
