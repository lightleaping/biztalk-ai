-- review_item was first created for the legacy review model and later reused
-- by the spaced-repetition model. The current model does not populate these
-- three legacy columns; keep old data but remove the incompatible NOT NULLs.
ALTER TABLE review_item
    MODIFY COLUMN user_response TEXT NULL,
    MODIFY COLUMN correct_answer TEXT NULL,
    MODIFY COLUMN feedback TEXT NULL;
