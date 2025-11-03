-- V001__init.sql : Initial schema for Car REST Service
-- Tables: manufacturer, model_year, body_style, model_year_body_style, source_record

CREATE TABLE IF NOT EXISTS manufacturer (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS model_year (
    id UUID PRIMARY KEY,
    make_id UUID NOT NULL,
    model_name TEXT NOT NULL,
    year INTEGER NOT NULL,
    CONSTRAINT fk_model_year_make FOREIGN KEY (make_id) REFERENCES manufacturer(id) ON DELETE CASCADE,
    CONSTRAINT uq_model_year UNIQUE (make_id, model_name, year)
);

CREATE INDEX IF NOT EXISTS idx_model_year_model_name ON model_year (model_name);
CREATE INDEX IF NOT EXISTS idx_model_year_year ON model_year (year);

CREATE TABLE IF NOT EXISTS body_style (
    id UUID PRIMARY KEY,
    name TEXT NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS model_year_body_style (
    model_year_id UUID NOT NULL,
    body_style_id UUID NOT NULL,
    CONSTRAINT fk_mybs_model_year FOREIGN KEY (model_year_id) REFERENCES model_year(id) ON DELETE CASCADE,
    CONSTRAINT fk_mybs_body_style FOREIGN KEY (body_style_id) REFERENCES body_style(id) ON DELETE CASCADE,
    CONSTRAINT pk_mybs PRIMARY KEY (model_year_id, body_style_id)
);

CREATE TABLE IF NOT EXISTS source_record (
    id UUID PRIMARY KEY,
    model_year_id UUID,
    source TEXT NOT NULL,
    source_object_id TEXT NULL,
    raw_make TEXT NULL,
    raw_model TEXT NULL,
    raw_year TEXT NULL,
    raw_category TEXT NULL,
    row_hash TEXT NULL,
    file_name TEXT NULL,
    imported_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_source_record_model_year FOREIGN KEY (model_year_id) REFERENCES model_year(id) ON DELETE CASCADE
);
