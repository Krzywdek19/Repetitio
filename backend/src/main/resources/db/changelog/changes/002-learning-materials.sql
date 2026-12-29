--liquibase formatted sql
--changeset repetitio:002-learning-materials
CREATE TABLE subjects (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    name VARCHAR(120) NOT NULL CHECK (length(btrim(name)) > 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0)
);
CREATE INDEX subjects_user_id_idx ON subjects(user_id, id);

CREATE TABLE notes (
    id UUID PRIMARY KEY,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    title VARCHAR(200) NOT NULL CHECK (length(btrim(title)) > 0),
    content JSONB NOT NULL CHECK (jsonb_typeof(content) = 'object'),
    search_text TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    UNIQUE (id, subject_id)
);
CREATE INDEX notes_subject_id_idx ON notes(subject_id, id);

CREATE TABLE flashcards (
    id UUID PRIMARY KEY,
    subject_id UUID NOT NULL REFERENCES subjects(id) ON DELETE CASCADE,
    question VARCHAR(4000) NOT NULL CHECK (length(btrim(question)) > 0),
    answer VARCHAR(8000) NOT NULL CHECK (length(btrim(answer)) > 0),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    version BIGINT NOT NULL DEFAULT 0 CHECK (version >= 0),
    UNIQUE (id, subject_id)
);
CREATE INDEX flashcards_subject_id_idx ON flashcards(subject_id, id);

CREATE TABLE flashcard_sources (
    flashcard_id UUID NOT NULL,
    note_id UUID NOT NULL,
    subject_id UUID NOT NULL,
    PRIMARY KEY (flashcard_id, note_id),
    FOREIGN KEY (flashcard_id, subject_id) REFERENCES flashcards(id, subject_id) ON DELETE CASCADE,
    FOREIGN KEY (note_id, subject_id) REFERENCES notes(id, subject_id) ON DELETE CASCADE
);
CREATE INDEX flashcard_sources_note_id_idx ON flashcard_sources(note_id, subject_id);
