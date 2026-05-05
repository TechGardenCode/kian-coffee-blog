CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE post (
  id              UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
  slug            TEXT         NOT NULL UNIQUE,
  title           TEXT         NOT NULL,
  description     TEXT,
  body_md         TEXT         NOT NULL,
  body_html       TEXT,
  body_html_at    TIMESTAMPTZ,
  cover_image_id  UUID,
  tags            TEXT[]       NOT NULL DEFAULT '{}',
  status          TEXT         NOT NULL DEFAULT 'draft',
  published_at    TIMESTAMPTZ,
  reading_minutes INT,
  author_sub      UUID         NOT NULL,
  created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
  updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
  deleted_at      TIMESTAMPTZ,

  CONSTRAINT post_status_chk CHECK (status IN ('draft','published','archived')),
  CONSTRAINT post_published_chk CHECK (
    (status = 'published' AND published_at IS NOT NULL)
    OR (status <> 'published')
  )
);

CREATE INDEX post_status_published_at_idx
  ON post (status, published_at DESC NULLS LAST)
  WHERE deleted_at IS NULL;

CREATE INDEX post_tags_gin_idx
  ON post USING GIN (tags);

CREATE INDEX post_slug_active_idx
  ON post (slug)
  WHERE deleted_at IS NULL;
