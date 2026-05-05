CREATE OR REPLACE FUNCTION trg_post_updated_at() RETURNS trigger AS $$
BEGIN
  NEW.updated_at = now();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER post_updated_at
  BEFORE UPDATE ON post
  FOR EACH ROW
  EXECUTE FUNCTION trg_post_updated_at();
