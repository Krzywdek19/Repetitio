--liquibase formatted sql
--changeset repetitio:007-accepted-reviews splitStatements:false
CREATE TABLE accepted_reviews (
    deck_id UUID NOT NULL REFERENCES decks(id),
    session_id UUID NOT NULL,
    item_id UUID NOT NULL,
    attempt_id UUID NOT NULL,
    retry_key UUID NOT NULL,
    card_id UUID NOT NULL,
    card_version BIGINT NOT NULL CHECK (card_version >= 0),
    sequence BIGINT NOT NULL CHECK (sequence > 0),
    rating TEXT NOT NULL CHECK (rating IN ('AGAIN','HARD','GOOD','EASY')),
    kind TEXT NOT NULL CHECK (kind IN ('NEW','DUE','PRACTICE')),
    reviewed_at TIMESTAMPTZ NOT NULL,
    due_at TIMESTAMPTZ NOT NULL,
    settings_version BIGINT NOT NULL CHECK (settings_version >= 0),
    algorithm TEXT NOT NULL,
    revision TEXT NOT NULL,
    retention NUMERIC(3,2) NOT NULL CHECK (retention BETWEEN 0.80 AND 0.97),
    policy TEXT NOT NULL,
    sm2_revision TEXT NOT NULL,
    fsrs_revision TEXT NOT NULL,
    sm2_applied BOOLEAN NOT NULL CHECK (sm2_applied = (kind <> 'PRACTICE')),
    successor_id UUID,
    PRIMARY KEY (deck_id, attempt_id),
    UNIQUE (deck_id, retry_key),
    UNIQUE (deck_id, card_id, sequence),
    UNIQUE (deck_id, session_id, attempt_id, card_id),
    FOREIGN KEY (deck_id, session_id, item_id, attempt_id, card_id)
        REFERENCES study_items(deck_id, session_id, id, attempt_id, card_id),
    CHECK (successor_id IS NULL OR rating='AGAIN'),
    FOREIGN KEY (deck_id, session_id, successor_id)
        REFERENCES study_items(deck_id, session_id, id) DEFERRABLE INITIALLY DEFERRED
);
ALTER TABLE study_items ADD FOREIGN KEY (deck_id, session_id, predecessor, card_id)
    REFERENCES accepted_reviews(deck_id, session_id, attempt_id, card_id);
CREATE INDEX reviews_history ON accepted_reviews(deck_id, reviewed_at DESC, sequence DESC, attempt_id);
CREATE INDEX reviews_session ON accepted_reviews(deck_id, session_id, reviewed_at DESC);
CREATE INDEX reviews_card ON accepted_reviews(deck_id, card_id, reviewed_at DESC);
