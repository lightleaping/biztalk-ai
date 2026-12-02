-- Insert Code Review Scenario
INSERT IGNORE INTO scenario (code, title, description)
VALUES ('CODE_REVIEW_V1', 'Code Review Feedback (Developer English)',
        'Requesting code review feedback from senior developer and discussing improvements');

-- Get scenario ID (either newly inserted or existing)
SET @scn_id = (SELECT id FROM scenario WHERE code = 'CODE_REVIEW_V1');

-- Stages
INSERT INTO stage (scenario_id, name, content, order_no, is_terminal, audio_url)
VALUES
    (@scn_id, 'RequestReview',
     'Hi [Senior Name], I''ve just finished implementing the user authentication module. Could you please take a look at the code when you have a moment?',
     1, FALSE, NULL),
    (@scn_id, 'PresentCode',
     'I''ve attached the pull request with the main changes. The implementation includes JWT token generation, password hashing, and session management.',
     2, FALSE, NULL),
    (@scn_id, 'DiscussFeedback',
     'I see your comments about the error handling. You''re right, we should add more specific exception types. How would you suggest we structure the error responses?',
     3, FALSE, NULL),
    (@scn_id, 'ImplementChanges',
     'That makes perfect sense. I''ll refactor the error handling and add unit tests for the edge cases. Should I also update the API documentation?',
     4, FALSE, NULL),
    (@scn_id, 'FinalReview',
     'Great! I''ve implemented all the suggested changes. The code is now more maintainable and follows our coding standards. Thanks for the thorough review!',
     5, TRUE, NULL);

-- Capture Stage IDs
SELECT id INTO @st_req FROM stage WHERE scenario_id=@scn_id AND name='RequestReview' LIMIT 1;
SELECT id INTO @st_pres FROM stage WHERE scenario_id=@scn_id AND name='PresentCode' LIMIT 1;
SELECT id INTO @st_disc FROM stage WHERE scenario_id=@scn_id AND name='DiscussFeedback' LIMIT 1;
SELECT id INTO @st_impl FROM stage WHERE scenario_id=@scn_id AND name='ImplementChanges' LIMIT 1;
SELECT id INTO @st_final FROM stage WHERE scenario_id=@scn_id AND name='FinalReview' LIMIT 1;

-- Choices
INSERT INTO choice (stage_id, text, next_stage_id, score_delta, hint) VALUES
    (@st_req, 'I''d appreciate your feedback on the authentication logic', @st_pres, 2, 'Specific feedback request'),
    (@st_req, 'Let me know if you find any issues or improvements', @st_pres, 1, 'General review request'),
    (@st_pres, 'I''ve included unit tests and documentation', @st_disc, 3, 'Emphasize testing and documentation'),
    (@st_pres, 'The code follows our team''s coding standards', @st_disc, 1, 'Mention coding standards compliance'),
    (@st_disc, 'I agree, we should implement proper error handling', @st_impl, 2, 'Positive acceptance of feedback'),
    (@st_disc, 'Could you show me an example of better error handling?', @st_impl, 1, 'Request specific example'),
    (@st_impl, 'I''ll also add integration tests for the new error handling', @st_final, 3, 'Additional testing plan'),
    (@st_impl, 'Should I create a separate branch for these changes?', @st_final, 2, 'Branch strategy question'),
    (@st_impl, 'I''ll update the README with the new error handling approach', @st_final, 1, 'Documentation update plan');

-- Link first stage
UPDATE scenario SET first_stage_id = @st_req WHERE id = @scn_id;
