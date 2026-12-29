--liquibase formatted sql
--changeset repetitio:005-learning-settings splitStatements:false
CREATE TABLE learning_settings (
    deck_id UUID PRIMARY KEY REFERENCES decks(id) ON DELETE CASCADE,
    algorithm VARCHAR(16) NOT NULL,
    revision VARCHAR(32) NOT NULL,
    retention NUMERIC(3,2),
    version BIGINT NOT NULL CHECK (version > 0),
    CHECK ((algorithm='SM2' AND revision='sm2-1' AND retention IS NULL)
        OR (algorithm='FSRS' AND revision='fsrs6-1' AND retention IS NOT NULL AND retention BETWEEN 0.80 AND 0.97))
);
