-- Slaughterhouse schema for Neon (PostgreSQL).
-- Run once against your Neon database, e.g. in the Neon SQL editor.

CREATE TABLE IF NOT EXISTS animal
(
  animal_id         INTEGER PRIMARY KEY,
  arrival_time      TIMESTAMPTZ NOT NULL,
  registration_time TIMESTAMPTZ,
  species           VARCHAR(20),
  weight            REAL,
  origin            VARCHAR(60)
);

-- Adds origin to databases created before the column existed.
ALTER TABLE animal ADD COLUMN IF NOT EXISTS origin VARCHAR(60);

CREATE TABLE IF NOT EXISTS tray
(
  tray_id    INTEGER PRIMARY KEY,
  max_weight REAL        NOT NULL,
  part_type  VARCHAR(40) NOT NULL
);

CREATE TABLE IF NOT EXISTS part
(
  part_id           INTEGER PRIMARY KEY,
  animal_id         INTEGER     NOT NULL REFERENCES animal (animal_id),
  tray_id           INTEGER REFERENCES tray (tray_id) ON DELETE SET NULL,
  part_weight       REAL        NOT NULL,
  part_type         VARCHAR(40) NOT NULL,
  registration_time TIMESTAMPTZ
);

-- Single-table inheritance for Product: HalfAnimalProduct uses animal_type,
-- RepackProduct uses part_type and quantity.
CREATE TABLE IF NOT EXISTS product
(
  product_id       INTEGER PRIMARY KEY,
  product_category VARCHAR(30) NOT NULL,
  packed_time      TIMESTAMPTZ,
  destination      VARCHAR(255),
  animal_type      VARCHAR(20),
  part_type        VARCHAR(40),
  quantity         INTEGER
);

CREATE TABLE IF NOT EXISTS product_tray
(
  product_id INTEGER NOT NULL REFERENCES product (product_id) ON DELETE CASCADE,
  tray_id    INTEGER NOT NULL REFERENCES tray (tray_id),
  PRIMARY KEY (product_id, tray_id)
);

CREATE INDEX IF NOT EXISTS idx_part_animal ON part (animal_id);
CREATE INDEX IF NOT EXISTS idx_part_tray ON part (tray_id);
CREATE INDEX IF NOT EXISTS idx_product_tray_tray ON product_tray (tray_id);