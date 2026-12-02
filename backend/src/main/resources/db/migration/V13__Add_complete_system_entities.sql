-- V13: Add new entities for complete system
-- Migration for all new domain entities

-- Characters table
CREATE TABLE IF NOT EXISTS characters (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    role VARCHAR(100) NOT NULL,
    personality TEXT NOT NULL,
    background TEXT NOT NULL,
    voice_settings TEXT,
    avatar_url VARCHAR(500),
    initial_likability INT DEFAULT 50,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- User Character Relationships table
CREATE TABLE IF NOT EXISTS user_character_relationships (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    likability_score DOUBLE DEFAULT 50.0,
    conversation_count INT DEFAULT 0,
    last_conversation_at TIMESTAMP NULL,
    relationship_level VARCHAR(50) DEFAULT 'stranger',
    unlocked_endings TEXT,
    personal_notes TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_character (user_id, character_id)
);

-- Free Conversation Sessions table
CREATE TABLE IF NOT EXISTS free_conversation_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    character_id BIGINT NOT NULL,
    topic TEXT,
    context TEXT,
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL,
    message_count INT DEFAULT 0,
    average_response_time DOUBLE,
    satisfaction_score DOUBLE
);

-- Conversation Messages table
CREATE TABLE IF NOT EXISTS conversation_messages (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    sender_type VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    message_type VARCHAR(20) DEFAULT 'text',
    audio_url VARCHAR(500),
    sentiment VARCHAR(20),
    is_edited BOOLEAN DEFAULT FALSE,
    edit_history TEXT
);

-- Detailed Feedback table
CREATE TABLE IF NOT EXISTS detailed_feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_turn_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    original_input TEXT NOT NULL,
    corrected_text TEXT NOT NULL,
    grammar_score INT NOT NULL,
    politeness_score INT NOT NULL,
    clarity_score INT NOT NULL,
    business_appropriateness_score INT NOT NULL,
    overall_score INT NOT NULL,
    detailed_analysis TEXT NOT NULL,
    suggestions TEXT NOT NULL,
    key_phrases_used TEXT NOT NULL,
    key_phrases_missed TEXT NOT NULL,
    pronunciation_score DOUBLE,
    fluency_score DOUBLE,
    confidence_score DOUBLE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Feedback Categories table
CREATE TABLE IF NOT EXISTS feedback_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT NOT NULL,
    weight DOUBLE NOT NULL,
    criteria TEXT NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- User Feedback Stats table
CREATE TABLE IF NOT EXISTS user_feedback_stats (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category_name VARCHAR(100) NOT NULL,
    average_score DOUBLE NOT NULL,
    total_attempts INT NOT NULL,
    improvement_trend TEXT NOT NULL,
    weak_areas TEXT NOT NULL,
    strong_areas TEXT NOT NULL,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_category (user_id, category_name)
);

-- Feedback History table
CREATE TABLE IF NOT EXISTS feedback_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    feedback_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    notes TEXT
);

-- Review Queue table
CREATE TABLE IF NOT EXISTS review_queue (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    review_item_id BIGINT NOT NULL,
    scheduled_at TIMESTAMP NOT NULL,
    priority INT NOT NULL,
    status VARCHAR(20) DEFAULT 'pending',
    attempts INT DEFAULT 0,
    last_attempt_at TIMESTAMP NULL,
    next_review_at TIMESTAMP NULL,
    interval_days INT DEFAULT 1,
    ease_factor DOUBLE DEFAULT 2.5,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Review Sessions table
CREATE TABLE IF NOT EXISTS review_sessions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP NULL,
    total_items INT DEFAULT 0,
    completed_items INT DEFAULT 0,
    correct_answers INT DEFAULT 0,
    incorrect_answers INT DEFAULT 0,
    average_response_time DOUBLE,
    session_type VARCHAR(50) DEFAULT 'daily',
    is_completed BOOLEAN DEFAULT FALSE,
    time_spent INT DEFAULT 0
);

-- Review Statistics table
CREATE TABLE IF NOT EXISTS review_statistics (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    date DATE NOT NULL,
    total_reviews INT DEFAULT 0,
    correct_reviews INT DEFAULT 0,
    incorrect_reviews INT DEFAULT 0,
    average_score DOUBLE DEFAULT 0.0,
    time_spent INT DEFAULT 0,
    streak_days INT DEFAULT 0,
    longest_streak INT DEFAULT 0,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY unique_user_date (user_id, date)
);

-- Review Item History table
CREATE TABLE IF NOT EXISTS review_item_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    review_item_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    session_id BIGINT NOT NULL,
    user_answer TEXT NOT NULL,
    is_correct BOOLEAN NOT NULL,
    response_time INT NOT NULL,
    difficulty VARCHAR(20) NOT NULL,
    feedback TEXT,
    reviewed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Spaced Repetition Settings table
CREATE TABLE IF NOT EXISTS spaced_repetition_settings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    algorithm VARCHAR(20) DEFAULT 'SM-2',
    initial_interval INT DEFAULT 1,
    max_interval INT DEFAULT 365,
    ease_factor_min DOUBLE DEFAULT 1.3,
    ease_factor_max DOUBLE DEFAULT 2.5,
    new_cards_per_day INT DEFAULT 20,
    review_cards_per_day INT DEFAULT 100,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Scenario Endings table
CREATE TABLE IF NOT EXISTS scenario_endings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    scenario_id BIGINT NOT NULL,
    character_id BIGINT,
    ending_name VARCHAR(200) NOT NULL,
    description TEXT NOT NULL,
    ending_type VARCHAR(50) NOT NULL,
    requirements TEXT NOT NULL,
    rarity VARCHAR(50) NOT NULL,
    unlock_message TEXT NOT NULL,
    image_url VARCHAR(500),
    audio_url VARCHAR(500),
    points INT DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- User Endings table
CREATE TABLE IF NOT EXISTS user_endings (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    ending_id BIGINT NOT NULL,
    session_id BIGINT NOT NULL,
    achieved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    score INT NOT NULL,
    play_time INT NOT NULL,
    choices TEXT NOT NULL,
    is_shared BOOLEAN DEFAULT FALSE,
    share_count INT DEFAULT 0
);

-- Ending Collection table
CREATE TABLE IF NOT EXISTS ending_collection (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    total_endings INT DEFAULT 0,
    unlocked_endings INT DEFAULT 0,
    perfect_endings INT DEFAULT 0,
    secret_endings INT DEFAULT 0,
    collection_progress DOUBLE DEFAULT 0.0,
    last_updated TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- User Badge Achievements table
CREATE TABLE IF NOT EXISTS user_badge_achievements (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    badge_id BIGINT NOT NULL,
    achieved_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    achievement_context TEXT NOT NULL,
    is_notified BOOLEAN DEFAULT FALSE,
    is_displayed BOOLEAN DEFAULT FALSE
);

-- Audio Files table
CREATE TABLE IF NOT EXISTS audio_files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    file_size BIGINT NOT NULL,
    duration DOUBLE NOT NULL,
    audio_format VARCHAR(20) NOT NULL,
    quality VARCHAR(20) NOT NULL,
    language VARCHAR(20) NOT NULL,
    transcription TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP NULL
);

-- API Usage Logs table
CREATE TABLE IF NOT EXISTS api_usage_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    api_type VARCHAR(50) NOT NULL,
    endpoint VARCHAR(200) NOT NULL,
    request_data TEXT NOT NULL,
    response_data TEXT NOT NULL,
    tokens_used INT,
    cost DOUBLE,
    response_time INT NOT NULL,
    status_code INT NOT NULL,
    error_message TEXT,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default feedback categories
INSERT IGNORE INTO feedback_categories (name, description, weight, criteria) VALUES
('grammar', 'Grammar accuracy and correctness', 0.25, '{"min_score": 0, "max_score": 100, "evaluation_criteria": ["subject_verb_agreement", "tense_consistency", "sentence_structure"]}'),
('politeness', 'Politeness and formality level', 0.20, '{"min_score": 0, "max_score": 100, "evaluation_criteria": ["formal_language", "courtesy_expressions", "tone_appropriateness"]}'),
('clarity', 'Clarity and comprehensibility', 0.25, '{"min_score": 0, "max_score": 100, "evaluation_criteria": ["message_clarity", "specificity", "conciseness"]}'),
('business_appropriateness', 'Business context appropriateness', 0.30, '{"min_score": 0, "max_score": 100, "evaluation_criteria": ["business_vocabulary", "professional_tone", "context_relevance"]}');

-- Insert default characters
INSERT IGNORE INTO characters (name, role, personality, background, initial_likability) VALUES
('James Chen', 'Product Manager', '{"professional": 0.9, "friendly": 0.7, "analytical": 0.8, "direct": 0.6}', 'Experienced product manager with 8 years in tech industry. Focuses on data-driven decisions and team collaboration.', 50),
('Sarah Johnson', 'HR Director', '{"empathetic": 0.9, "professional": 0.8, "supportive": 0.9, "diplomatic": 0.8}', 'Human resources professional with expertise in employee relations and organizational development.', 50),
('Michael Rodriguez', 'CEO', '{"visionary": 0.9, "decisive": 0.8, "charismatic": 0.7, "strategic": 0.9}', 'Founder and CEO with 15 years of experience building successful companies in the technology sector.', 50),
('Emily Watson', 'Client Relations Manager', '{"customer_focused": 0.9, "patient": 0.8, "persuasive": 0.7, "detail_oriented": 0.8}', 'Client relations expert specializing in maintaining long-term business partnerships and customer satisfaction.', 50);

-- Insert default badges
INSERT IGNORE INTO badges (name, description, icon, category, criteria, rarity, points) VALUES
('First Steps', 'Complete your first conversation', '🎯', 'MILESTONE', '{"type": "completion", "count": 1}', 'COMMON', 10),
('Grammar Master', 'Achieve 90% grammar score in 5 sessions', '📚', 'SKILL', '{"type": "grammar_score", "threshold": 90, "sessions": 5}', 'RARE', 50),
('Politeness Expert', 'Maintain 85% politeness score in 10 sessions', '🤝', 'SKILL', '{"type": "politeness_score", "threshold": 85, "sessions": 10}', 'RARE', 50),
('Perfect Score', 'Achieve 100% overall score in any session', '⭐', 'ACHIEVEMENT', '{"type": "perfect_score", "count": 1}', 'EPIC', 100),
('Streak Master', 'Complete 7 consecutive days of practice', '🔥', 'MILESTONE', '{"type": "streak", "days": 7}', 'RARE', 75),
('Character Friend', 'Reach 80+ likability with any character', '💝', 'SOCIAL', '{"type": "likability", "threshold": 80}', 'UNCOMMON', 30),
('Review Champion', 'Complete 100 review items', '📖', 'SKILL', '{"type": "review_completion", "count": 100}', 'EPIC', 150),
('Ending Collector', 'Unlock 10 different endings', '🎭', 'SPECIAL', '{"type": "ending_unlock", "count": 10}', 'LEGENDARY', 200);
