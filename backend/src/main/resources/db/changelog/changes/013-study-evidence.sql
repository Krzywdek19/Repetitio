--liquibase formatted sql
--changeset repetitio:013-study-evidence splitStatements:false
-- Session retry identity and the time origin are write-once evidence.
CREATE FUNCTION reject_study_context_rewrite() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Immutable study evidence' USING ERRCODE = '23514';
END $$;

CREATE TRIGGER session_selection_immutable
BEFORE UPDATE OF plan_revision, selection ON study_sessions
FOR EACH ROW WHEN (OLD.plan_revision IS DISTINCT FROM NEW.plan_revision
    OR OLD.selection IS DISTINCT FROM NEW.selection)
EXECUTE FUNCTION reject_study_context_rewrite();

CREATE TRIGGER item_start_once
BEFORE UPDATE OF started_at ON study_items
FOR EACH ROW WHEN (OLD.started_at IS DISTINCT FROM NEW.started_at
    AND (OLD.started_at IS NOT NULL OR OLD.consumed OR NEW.consumed))
EXECUTE FUNCTION reject_study_context_rewrite();

ALTER TABLE study_sessions ADD CONSTRAINT valid_plan_binding CHECK (
    plan_revision IS NULL OR (
        plan_revision ~ '^[0-9a-f]{64}$'
        AND (selection->>'revision') IS NOT DISTINCT FROM plan_revision
        AND jsonb_typeof(selection->'slots') IS NOT DISTINCT FROM 'array'
        AND jsonb_array_length(selection->'slots') = initial_count
        AND initial_count > 0
    )
);
