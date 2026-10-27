-- Migration 003: recall status on products.
-- Requires migration 002. Runs in one transaction: if anything fails, nothing is changed.
--
-- A recalled product is marked instead of deleted, so it is still possible to
-- see afterwards what was recalled, when and why - and, through product_tray
-- and part, which animals it came from.
--
--  1. product.recalled_at   NULL until the product is recalled ("has been recalled" = NOT NULL)
--     product.recall_reason optional text, only allowed on a recalled product
--  2. triggers that lock a recalled product and the trace back to its animals
--     (see "Recall protection" in schema.sql)

BEGIN;

-- Stop if the migration has already run.
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.columns
             WHERE table_name = 'product' AND column_name = 'recalled_at') THEN
    RAISE EXCEPTION 'Migration 003 has already been run';
  END IF;
END $$;

-- ------------------------------------------------------------------ 1. Columns

ALTER TABLE product
  ADD COLUMN recalled_at   TIMESTAMPTZ,
  ADD COLUMN recall_reason VARCHAR(255);

ALTER TABLE product ADD CONSTRAINT product_recall_reason_needs_recall
  CHECK (recall_reason IS NULL OR recalled_at IS NOT NULL);
ALTER TABLE product ADD CONSTRAINT product_recalled_after_packing
  CHECK (recalled_at >= packed_time);

-- Partial: only the few recalled products are in the index.
CREATE INDEX idx_product_recalled ON product (recalled_at)
  WHERE recalled_at IS NOT NULL;

-- ------------------------------------------------------------- 2. Protection

CREATE FUNCTION recall_protection_off() RETURNS BOOLEAN
LANGUAGE sql STABLE AS $$
  SELECT COALESCE(current_setting('slaughterhouse.maintenance', TRUE), '') = 'on'
$$;

CREATE FUNCTION is_recalled(p_product_id INTEGER) RETURNS BOOLEAN
LANGUAGE sql STABLE AS $$
  SELECT EXISTS (SELECT 1 FROM product
                 WHERE product_id = p_product_id AND recalled_at IS NOT NULL)
$$;

CREATE FUNCTION tray_in_recalled_product(p_tray_id INTEGER) RETURNS BOOLEAN
LANGUAGE sql STABLE AS $$
  SELECT EXISTS (SELECT 1 FROM product_tray pt JOIN product pr ON pr.product_id = pt.product_id
                 WHERE pt.tray_id = p_tray_id AND pr.recalled_at IS NOT NULL)
$$;

CREATE FUNCTION protect_recalled_product() RETURNS TRIGGER
LANGUAGE plpgsql AS $$
BEGIN
  IF OLD.recalled_at IS NOT NULL AND NOT recall_protection_off()
     AND (TG_OP = 'DELETE' OR NEW IS DISTINCT FROM OLD) THEN
    RAISE EXCEPTION 'Product % has been recalled and cannot be changed or deleted', OLD.product_id
      USING ERRCODE = 'restrict_violation';
  END IF;
  RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END $$;

CREATE FUNCTION protect_recalled_product_trays() RETURNS TRIGGER
LANGUAGE plpgsql AS $$
BEGIN
  IF NOT recall_protection_off()
     AND ((TG_OP <> 'INSERT' AND is_recalled(OLD.product_id))
       OR (TG_OP <> 'DELETE' AND is_recalled(NEW.product_id))) THEN
    RAISE EXCEPTION 'The trays of a recalled product cannot be changed'
      USING ERRCODE = 'restrict_violation';
  END IF;
  RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END $$;

CREATE FUNCTION protect_recalled_parts() RETURNS TRIGGER
LANGUAGE plpgsql AS $$
BEGIN
  IF OLD.tray_id IS NOT NULL AND NOT recall_protection_off()
     AND (TG_OP = 'DELETE' OR NEW IS DISTINCT FROM OLD)
     AND tray_in_recalled_product(OLD.tray_id) THEN
    RAISE EXCEPTION 'Part % is in a recalled product and cannot be changed or deleted', OLD.part_id
      USING ERRCODE = 'restrict_violation';
  END IF;
  RETURN CASE WHEN TG_OP = 'DELETE' THEN OLD ELSE NEW END;
END $$;

CREATE TRIGGER product_recall_lock
  BEFORE UPDATE OR DELETE ON product
  FOR EACH ROW EXECUTE FUNCTION protect_recalled_product();

CREATE TRIGGER product_tray_recall_lock
  BEFORE INSERT OR UPDATE OR DELETE ON product_tray
  FOR EACH ROW EXECUTE FUNCTION protect_recalled_product_trays();

CREATE TRIGGER part_recall_lock
  BEFORE UPDATE OR DELETE ON part
  FOR EACH ROW EXECUTE FUNCTION protect_recalled_parts();

COMMIT;
