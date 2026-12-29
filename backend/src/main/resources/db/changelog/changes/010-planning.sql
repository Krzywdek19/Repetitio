--liquibase formatted sql
--changeset repetitio:010-planning splitStatements:false
CREATE TABLE planning_history (
    deck_id UUID NOT NULL REFERENCES decks(id),
    version BIGINT NOT NULL CHECK (version > 0),
    previous BIGINT GENERATED ALWAYS AS (NULLIF(version - 1, 0)) STORED,
    PRIMARY KEY (deck_id, version),
    FOREIGN KEY (deck_id, previous) REFERENCES planning_history(deck_id, version),
    effective_at TIMESTAMPTZ NOT NULL,
    action TEXT NOT NULL CHECK (action IN ('SETTINGS','CREATE','EDIT','REPLACE','CANCEL','EXPIRE')),
    zone TEXT NOT NULL CHECK (length(zone) BETWEEN 1 AND 100),
    daily_seconds INTEGER CHECK (daily_seconds BETWEEN 1 AND 86400),
    paused BOOLEAN NOT NULL,
    goal_id UUID,
    target_date DATE,
    cutoff TIMESTAMPTZ CHECK (cutoff > effective_at),
    after_policy TEXT CHECK (after_policy IN ('CONTINUE','PAUSE','NEXT_GOAL')),
    next_id UUID CHECK (next_id <> goal_id),
    next_date DATE CHECK (next_date > target_date),
    next_cutoff TIMESTAMPTZ CHECK (next_cutoff > cutoff),
    CHECK (num_nonnulls(goal_id,target_date,cutoff,after_policy) IN (0,4)),
    CHECK (num_nonnulls(next_id,next_date,next_cutoff) = CASE WHEN after_policy='NEXT_GOAL' THEN 3 ELSE 0 END),
    CHECK (action NOT IN ('CREATE','EDIT','REPLACE') OR goal_id IS NOT NULL),
    CHECK (action <> 'CANCEL' OR goal_id IS NULL)
);

CREATE FUNCTION protect_planning_history() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'Immutable planning history' USING ERRCODE='23514';
END $$;
CREATE TRIGGER immutable_planning BEFORE UPDATE OR DELETE ON planning_history
FOR EACH ROW EXECUTE FUNCTION protect_planning_history();

DO $$
DECLARE runtime_role text := nullif(current_setting('repetitio.runtime_role', true), '');
BEGIN
    IF runtime_role IS NOT NULL AND runtime_role <> current_user THEN
        EXECUTE format('REVOKE UPDATE, DELETE ON planning_history FROM %I', runtime_role);
        EXECUTE format('GRANT SELECT, INSERT ON planning_history TO %I', runtime_role);
    END IF;
END $$;
