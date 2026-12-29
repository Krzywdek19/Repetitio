--liquibase formatted sql
--changeset repetitio:004-decks splitStatements:false
LOCK TABLE subjects, flashcards IN SHARE ROW EXCLUSIVE MODE;
CREATE TABLE decks (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL CHECK (length(btrim(name)) > 0),
    is_default BOOLEAN NOT NULL DEFAULT false,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    UNIQUE (id, subject_id)
);
CREATE UNIQUE INDEX decks_one_default ON decks(subject_id) WHERE is_default;
CREATE INDEX decks_subject ON decks(subject_id, id);

INSERT INTO decks(subject_id, name, is_default) SELECT id, 'Default', true FROM subjects;
ALTER TABLE flashcards ADD COLUMN deck_id UUID;
UPDATE flashcards f SET deck_id = d.id FROM decks d WHERE d.subject_id = f.subject_id AND d.is_default;
ALTER TABLE flashcards ALTER COLUMN deck_id SET NOT NULL,
    ADD UNIQUE (id, deck_id),
    ADD FOREIGN KEY (deck_id, subject_id) REFERENCES decks(id, subject_id);
CREATE INDEX flashcards_deck ON flashcards(deck_id, id);

CREATE FUNCTION provision_default_deck() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    INSERT INTO decks(subject_id, name, is_default) VALUES (NEW.id, 'Default', true);
    RETURN NEW;
END $$;
CREATE TRIGGER subject_default_deck AFTER INSERT ON subjects
    FOR EACH ROW EXECUTE FUNCTION provision_default_deck();

-- Keep existing writers operational during the rollout.
CREATE FUNCTION assign_default_deck() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    SELECT id INTO NEW.deck_id FROM decks WHERE subject_id = NEW.subject_id AND is_default;
    RETURN NEW;
END $$;
CREATE TRIGGER legacy_card_deck BEFORE INSERT ON flashcards
    FOR EACH ROW WHEN (NEW.deck_id IS NULL) EXECUTE FUNCTION assign_default_deck();
