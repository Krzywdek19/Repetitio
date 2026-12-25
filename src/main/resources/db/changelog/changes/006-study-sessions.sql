--liquibase formatted sql
--changeset repetitio:006-study-sessions splitStatements:false
CREATE TABLE learning_progress (
    deck_id UUID NOT NULL,
    card_id UUID NOT NULL,
    PRIMARY KEY (deck_id, card_id),
    FOREIGN KEY (card_id, deck_id) REFERENCES flashcards(id, deck_id) ON DELETE CASCADE,
    sequence BIGINT NOT NULL CHECK (sequence > 0),
    reviewed_at TIMESTAMPTZ NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    sm2_anchor TIMESTAMPTZ NOT NULL CHECK (sm2_anchor <= reviewed_at),
    state_schema SMALLINT NOT NULL CHECK (state_schema=1),
    sm2_revision TEXT NOT NULL CHECK (sm2_revision='sm2-1'),
    fsrs_revision TEXT NOT NULL CHECK (fsrs_revision='fsrs6-1'),
    sm2 JSONB NOT NULL CHECK (jsonb_typeof(sm2)='object'
        AND jsonb_exists_all(sm2, ARRAY['streak','intervalDays','easeHundredths'])),
    fsrs JSONB NOT NULL CHECK (jsonb_typeof(fsrs)='object' AND jsonb_exists_all(fsrs, ARRAY['difficulty','stability']))
);
CREATE INDEX progress_due ON learning_progress(deck_id, due_at, card_id);
CREATE INDEX flashcards_new ON flashcards(deck_id, created_at, id);

CREATE TABLE study_sessions (
    deck_id UUID NOT NULL REFERENCES decks(id) ON DELETE CASCADE,
    id UUID NOT NULL,
    PRIMARY KEY (deck_id, id),
    settings_version BIGINT NOT NULL CHECK (settings_version >= 0),
    algorithm TEXT NOT NULL,
    revision TEXT NOT NULL,
    retention NUMERIC(3,2) NOT NULL CHECK (retention BETWEEN 0.80 AND 0.97),
    initial_limit INTEGER NOT NULL CHECK (initial_limit BETWEEN 1 AND 50),
    initial_count INTEGER NOT NULL CHECK (initial_count BETWEEN 0 AND initial_limit),
    opened_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL CHECK (expires_at > opened_at),
    completed_at TIMESTAMPTZ CHECK (completed_at >= opened_at)
);

CREATE TABLE study_items (
    deck_id UUID NOT NULL,
    session_id UUID NOT NULL,
    id UUID NOT NULL,
    attempt_id UUID NOT NULL,
    card_id UUID NOT NULL,
    position INTEGER NOT NULL CHECK (position BETWEEN 1 AND 150),
    kind TEXT NOT NULL CHECK (kind IN ('NEW','DUE','PRACTICE')),
    occurrence SMALLINT NOT NULL CHECK (occurrence BETWEEN 1 AND 3),
    eligible_at TIMESTAMPTZ NOT NULL,
    card_version BIGINT NOT NULL CHECK (card_version >= 0),
    progress_version BIGINT NOT NULL CHECK (progress_version >= 0),
    predecessor UUID,
    exhausted BOOLEAN NOT NULL DEFAULT false,
    consumed BOOLEAN NOT NULL DEFAULT false,
    PRIMARY KEY (deck_id, session_id, id),
    FOREIGN KEY (deck_id, session_id) REFERENCES study_sessions(deck_id, id) ON DELETE CASCADE,
    UNIQUE (deck_id, session_id, position),
    UNIQUE (deck_id, attempt_id),
    UNIQUE (deck_id, session_id, id, attempt_id, card_id),
    UNIQUE (deck_id, predecessor),
    CHECK ((kind='PRACTICE') = (predecessor IS NOT NULL)),
    CHECK ((kind='PRACTICE') = (occurrence>1))
);
