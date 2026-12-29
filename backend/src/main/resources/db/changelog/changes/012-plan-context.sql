--liquibase formatted sql
--changeset repetitio:012-plan-context splitStatements:false
ALTER TABLE study_sessions ADD COLUMN plan_revision TEXT,
    ADD COLUMN selection JSONB,
    ADD CONSTRAINT selection_context CHECK ((plan_revision IS NULL AND selection IS NULL)
        OR (plan_revision IS NOT NULL AND length(plan_revision)=64 AND selection IS NOT NULL
            AND jsonb_typeof(selection)='object'));

CREATE INDEX open_study_by_deck ON study_sessions(deck_id, settings_version, expires_at)
    WHERE completed_at IS NULL;
CREATE INDEX last_initial_review ON accepted_reviews(deck_id, reviewed_at DESC, attempt_id)
    INCLUDE(kind) WHERE kind <> 'PRACTICE';

-- Resolve expiry from this immutable checkpoint and reviewed_at, including equal timestamp writes.
ALTER TABLE accepted_reviews ADD COLUMN preference_version BIGINT,
    ADD FOREIGN KEY (deck_id,preference_version) REFERENCES planning_history(deck_id,version);
CREATE FUNCTION capture_preference() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    SELECT max(version) INTO NEW.preference_version FROM planning_history WHERE deck_id=NEW.deck_id;
    RETURN NEW;
END $$;
CREATE TRIGGER review_context BEFORE INSERT ON accepted_reviews
FOR EACH ROW EXECUTE FUNCTION capture_preference();
