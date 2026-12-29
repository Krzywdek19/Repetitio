--liquibase formatted sql
--changeset repetitio:008-learning-integrity splitStatements:false
-- The active checkpoint must correspond to an actual observation.
ALTER TABLE learning_progress
    ADD CONSTRAINT checkpoint_review FOREIGN KEY (deck_id, card_id, sequence)
        REFERENCES accepted_reviews(deck_id, card_id, sequence),
    ADD CONSTRAINT scheduled_after_observation CHECK (due_at > reviewed_at),
    ADD CONSTRAINT valid_sm2_memory CHECK (
        jsonb_typeof(sm2->'streak') = 'number' AND (sm2->>'streak') ~ '^[0-9]+$'
        AND (sm2->>'streak')::numeric BETWEEN 0 AND least(sequence, 2147483647)
        AND jsonb_typeof(sm2->'intervalDays') = 'number' AND (sm2->>'intervalDays') ~ '^[0-9]+$'
        AND (sm2->>'intervalDays')::numeric BETWEEN 1 AND 36500
        AND jsonb_typeof(sm2->'easeHundredths') = 'number' AND (sm2->>'easeHundredths') ~ '^[0-9]+$'
        AND (sm2->>'easeHundredths')::numeric BETWEEN 130 AND 2147483647),
    ADD CONSTRAINT valid_fsrs_memory CHECK (
        jsonb_typeof(fsrs->'difficulty') = 'number' AND (fsrs->>'difficulty')::numeric BETWEEN 1 AND 10
        AND jsonb_typeof(fsrs->'stability') = 'number'
        AND (fsrs->>'stability')::numeric BETWEEN 0.001 AND 1.7976931348623157e308);

-- The earlier foreign keys establish the session and card. Verify both ends of a practice link.
ALTER TABLE accepted_reviews ADD UNIQUE (deck_id, attempt_id, successor_id);
ALTER TABLE study_items
    ADD UNIQUE (deck_id, session_id, id, predecessor),
    ADD CONSTRAINT practice_matches_receipt FOREIGN KEY (deck_id, predecessor, id)
        REFERENCES accepted_reviews(deck_id, attempt_id, successor_id),
    ADD CONSTRAINT introduction_version CHECK ((kind='NEW') = (progress_version=0)),
    ADD CONSTRAINT exhausted_after_consumption CHECK (NOT exhausted OR consumed);
ALTER TABLE accepted_reviews
    ADD CONSTRAINT receipt_matches_practice FOREIGN KEY (deck_id, session_id, successor_id, attempt_id)
        REFERENCES study_items(deck_id, session_id, id, predecessor) DEFERRABLE INITIALLY DEFERRED,
    ADD CONSTRAINT review_schedule CHECK (due_at > reviewed_at),
    ADD CONSTRAINT review_introduction CHECK ((kind='NEW') = (sequence=1));

-- Accepted attempts are append-only, including their retry bindings.
CREATE FUNCTION reject_review_rewrite() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Accepted reviews are immutable' USING ERRCODE = '23514';
END $$;
CREATE TRIGGER accepted_reviews_immutable BEFORE UPDATE OR DELETE ON accepted_reviews
    FOR EACH ROW EXECUTE FUNCTION reject_review_rewrite();
