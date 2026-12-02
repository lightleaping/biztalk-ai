ALTER TABLE community_posts ADD COLUMN source_session_id VARCHAR(100) NULL;
ALTER TABLE community_posts ADD COLUMN scenario_topic VARCHAR(255) NULL;
ALTER TABLE community_posts ADD COLUMN scenario_type VARCHAR(30) NULL;
ALTER TABLE community_posts ADD COLUMN scenario_difficulty VARCHAR(30) NULL;
CREATE INDEX idx_community_posts_source_session ON community_posts (source_session_id);
