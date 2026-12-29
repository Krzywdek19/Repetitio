--liquibase formatted sql
--changeset repetitio:011-review-timing splitStatements:false
ALTER TABLE study_items ADD COLUMN started_at TIMESTAMPTZ CHECK (started_at >= eligible_at);
ALTER TABLE accepted_reviews
    ADD COLUMN client_ms BIGINT,
    ADD COLUMN elapsed_ms BIGINT CHECK (elapsed_ms BETWEEN 0 AND 86400000),
    ADD COLUMN timing_policy TEXT CHECK (timing_policy='hybrid-1'),
    ADD COLUMN quality TEXT,
    ADD CONSTRAINT timing_shape CHECK (
        (timing_policy IS NULL AND num_nonnulls(client_ms, elapsed_ms, quality)=0)
        OR (timing_policy IS NOT NULL AND quality IS NOT NULL AND quality=CASE
            WHEN client_ms IS NULL THEN 'MISSING'
            WHEN client_ms NOT BETWEEN 250 AND 300000 THEN 'IMPLAUSIBLE'
            WHEN elapsed_ms IS NULL THEN 'UNVERIFIED'
            WHEN client_ms <= elapsed_ms THEN 'PLAUSIBLE'
            ELSE 'IMPLAUSIBLE' END));
CREATE INDEX review_pace ON accepted_reviews(deck_id,kind,reviewed_at DESC,attempt_id)
    INCLUDE(client_ms) WHERE quality='PLAUSIBLE';
