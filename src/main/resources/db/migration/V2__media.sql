CREATE TABLE media (
  id          UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
  filename    TEXT         NOT NULL,
  mime_type   TEXT         NOT NULL,
  bytes       BYTEA        NOT NULL,
  byte_count  INT          NOT NULL,
  width       INT,
  height      INT,
  uploaded_by UUID         NOT NULL,
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),

  CONSTRAINT media_mime_chk CHECK (mime_type IN
    ('image/png','image/jpeg','image/webp','image/gif','image/avif')),
  CONSTRAINT media_size_chk CHECK (byte_count <= 5 * 1024 * 1024)
);

ALTER TABLE post
  ADD CONSTRAINT post_cover_image_fk
  FOREIGN KEY (cover_image_id) REFERENCES media(id) ON DELETE SET NULL;
