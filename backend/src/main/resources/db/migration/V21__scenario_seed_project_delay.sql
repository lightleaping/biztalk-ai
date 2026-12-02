-- Insert Scenario
INSERT IGNORE INTO scenario (code, title, description)
VALUES ('PRJ_DELAY_REPORT_V1', 'Project Delay Report (Business English)',
        'Report project delays to PM in business tone and present risks and actions.');

SET @scn_id = (SELECT id FROM scenario WHERE code = 'PRJ_DELAY_REPORT_V1');

-- Stages
INSERT INTO stage (scenario_id, name, content, order_no, is_terminal, audio_url)
VALUES
    (@scn_id, 'Opening',
     'Hi [Manager Name], I’d like to give you a quick update on the timeline...',
     1, FALSE, NULL),
    (@scn_id, 'RiskSummary',
     'We’re currently one week behind due to integration issues with the payment gateway...',
     2, FALSE, NULL),
    (@scn_id, 'AskSupport',
     'To get back on track, we need your help to prioritize...',
     3, FALSE, NULL),
    (@scn_id, 'Closing',
     'If you agree, we can proceed with the adjusted plan and share a revised timeline by EOD.',
     4, TRUE, NULL);

-- Capture Stage IDs
SELECT id INTO @st_open FROM stage WHERE scenario_id=@scn_id AND name='Opening' LIMIT 1;
SELECT id INTO @st_risk FROM stage WHERE scenario_id=@scn_id AND name='RiskSummary' LIMIT 1;
SELECT id INTO @st_ask  FROM stage WHERE scenario_id=@scn_id AND name='AskSupport' LIMIT 1;
SELECT id INTO @st_close FROM stage WHERE scenario_id=@scn_id AND name='Closing' LIMIT 1;

-- Choices
INSERT INTO choice (stage_id, text, next_stage_id, score_delta, hint) VALUES
                                                                          (@st_open, 'Lead with context + ownership', @st_risk,  2, 'Simple background + responsibility acknowledgment'),
                                                                          (@st_open, 'Blame vendor first',            @st_risk, -2, 'Starting with blame shifting is not recommended'),
                                                                          (@st_risk, 'Propose concrete mitigation (parallelize tests, add hotfix slot)', @st_ask, 3, 'Present specific actions'),
                                                                          (@st_risk, 'Vague promise to catch up',                             @st_ask, -1, 'Vague expressions reduce trust'),
                                                                          (@st_ask,  'Ask to de-scope non-critical features',                 @st_close, 2, NULL),
                                                                          (@st_ask,  'Ask for additional reviewers',                          @st_close, 1, NULL);

-- Link first stage
UPDATE scenario SET first_stage_id = @st_open WHERE id = @scn_id;
