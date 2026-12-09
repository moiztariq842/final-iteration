-- =========================================================
-- Persian Language Learning App - Iteration 1 + Iteration 2 database
-- MySQL 5.7+ / MariaDB 10.2+
-- (The app also creates these tables automatically on first run,
--  see edu.persianlearningapp.dataaccesslayer.DatabaseConnection.)
-- =========================================================

CREATE DATABASE IF NOT EXISTS persian_app
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE persian_app;

-- UC-01: chapters
CREATE TABLE IF NOT EXISTS chapters (
    id          VARCHAR(36)  NOT NULL,
    title       VARCHAR(255) NOT NULL,
    created_at  TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-02: which components a chapter uses, and their order
CREATE TABLE IF NOT EXISTS chapter_components (
    id              VARCHAR(36) NOT NULL,
    chapter_id      VARCHAR(36) NOT NULL,
    component_type  VARCHAR(40) NOT NULL,
    sort_order      INT         NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_chapter_component (chapter_id, component_type),
    KEY idx_component_order (chapter_id, sort_order),
    CONSTRAINT fk_component_chapter FOREIGN KEY (chapter_id)
        REFERENCES chapters (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-03: the Persian / Urdu text inside each component (kept separate from the structure,
-- so re-ordering components never deletes their content)
CREATE TABLE IF NOT EXISTS component_contents (
    component_id  VARCHAR(36) NOT NULL,
    content       LONGTEXT    NOT NULL,
    PRIMARY KEY (component_id),
    CONSTRAINT fk_content_component FOREIGN KEY (component_id)
        REFERENCES chapter_components (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-04: glossary (each entry belongs to exactly one chapter)
CREATE TABLE IF NOT EXISTS glossary_entries (
    id            VARCHAR(36)  NOT NULL,
    chapter_id    VARCHAR(36)  NOT NULL,
    persian_word  VARCHAR(255) NOT NULL,
    urdu_meaning  VARCHAR(500) NOT NULL,
    created_at    TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    KEY idx_glossary_chapter (chapter_id),
    CONSTRAINT fk_glossary_chapter FOREIGN KEY (chapter_id)
        REFERENCES chapters (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =========================================================
-- Iteration 2: exercises (UC-05 to UC-08)
-- =========================================================

-- Which exercise types each chapter uses (FR-EX-02)
CREATE TABLE IF NOT EXISTS chapter_exercise_types (
    chapter_id     VARCHAR(36) NOT NULL,
    exercise_type  VARCHAR(30) NOT NULL,
    PRIMARY KEY (chapter_id, exercise_type),
    CONSTRAINT fk_exercise_type_chapter FOREIGN KEY (chapter_id)
        REFERENCES chapters (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Common data of every question (SRS 6.2). body_text = incomplete sentence (UC-07)
-- or source text (UC-08). display_order is unique inside a chapter (BR-04).
CREATE TABLE IF NOT EXISTS questions (
    id             VARCHAR(36)   NOT NULL,
    chapter_id     VARCHAR(36)   NOT NULL,
    exercise_type  VARCHAR(30)   NOT NULL,
    display_order  INT           NOT NULL,
    prompt         VARCHAR(1000) NOT NULL,
    body_text      TEXT          NULL,
    PRIMARY KEY (id),
    UNIQUE KEY uq_question_order (chapter_id, display_order),
    CONSTRAINT fk_question_chapter FOREIGN KEY (chapter_id)
        REFERENCES chapters (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-05: ordered answer options, exactly one is_correct = 1
CREATE TABLE IF NOT EXISTS question_options (
    id            VARCHAR(36)  NOT NULL,
    question_id   VARCHAR(36)  NOT NULL,
    option_order  INT          NOT NULL,
    option_text   VARCHAR(500) NOT NULL,
    is_correct    TINYINT(1)   NOT NULL,
    PRIMARY KEY (id),
    KEY idx_option_question (question_id, option_order),
    CONSTRAINT fk_option_question FOREIGN KEY (question_id)
        REFERENCES questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-06: ordered correct pairs
CREATE TABLE IF NOT EXISTS question_pairs (
    id          VARCHAR(36)  NOT NULL,
    question_id VARCHAR(36)  NOT NULL,
    pair_order  INT          NOT NULL,
    left_item   VARCHAR(500) NOT NULL,
    right_item  VARCHAR(500) NOT NULL,
    PRIMARY KEY (id),
    KEY idx_pair_question (question_id, pair_order),
    CONSTRAINT fk_pair_question FOREIGN KEY (question_id)
        REFERENCES questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- UC-07 and UC-08: model answer (answer_order 0, is_model = 1) + ordered alternatives
CREATE TABLE IF NOT EXISTS question_answers (
    id            VARCHAR(36)   NOT NULL,
    question_id   VARCHAR(36)   NOT NULL,
    answer_order  INT           NOT NULL,
    answer_text   VARCHAR(1000) NOT NULL,
    is_model      TINYINT(1)    NOT NULL,
    PRIMARY KEY (id),
    KEY idx_answer_question (question_id, answer_order),
    CONSTRAINT fk_answer_question FOREIGN KEY (question_id)
        REFERENCES questions (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
