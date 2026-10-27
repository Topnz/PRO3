-- Migration 001: normalisation + indexes.
-- Moves an existing database from the old schema to the one in schema.sql.
-- Runs in one transaction: if anything fails, nothing is changed.
--
--  1. country / destination lookup tables instead of free-text origin and destination
--  2. animal_type / part_type lookup tables - the rule "PORK_HAM belongs to PIG"
--     now lives in the database, and unknown types are rejected by foreign keys
--  3. product split into product + half_animal_product + repack_product
--     (class table inheritance instead of single table inheritance)
--  4. indexes for the animal finders and tray-by-part-type

BEGIN;

-- Stop if the migration has already run.
DO $$
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.tables WHERE table_name = 'country') THEN
    RAISE EXCEPTION 'Migration 001 has already been run';
  END IF;
END $$;

-- ------------------------------------------------------ 2. Animal and part types

CREATE TABLE animal_type
(
  name VARCHAR(20) PRIMARY KEY
);

INSERT INTO animal_type (name) VALUES ('COW'), ('PIG'), ('CHICKEN'), ('LAMB');

CREATE TABLE part_type
(
  name        VARCHAR(40) PRIMARY KEY,
  animal_type VARCHAR(20) NOT NULL REFERENCES animal_type (name)
);

INSERT INTO part_type (name, animal_type) VALUES
  ('BEEF_CHUCK', 'COW'), ('BEEF_RIB', 'COW'), ('BEEF_SIRLOIN', 'COW'),
  ('BEEF_TENDERLOIN', 'COW'), ('BEEF_ROUND', 'COW'), ('BEEF_BRISKET', 'COW'),
  ('BEEF_SHANK', 'COW'), ('BEEF_FLANK', 'COW'), ('BEEF_PLATE', 'COW'), ('BEEF_NECK', 'COW'),
  ('BEEF_OXTAIL', 'COW'), ('BEEF_TONGUE', 'COW'), ('BEEF_CHEEK', 'COW'), ('BEEF_LIVER', 'COW'),
  ('BEEF_HEART', 'COW'), ('BEEF_KIDNEY', 'COW'),
  ('PORK_SHOULDER', 'PIG'), ('PORK_LOIN', 'PIG'), ('PORK_TENDERLOIN', 'PIG'),
  ('PORK_BELLY', 'PIG'), ('PORK_HAM', 'PIG'), ('PORK_HOCK', 'PIG'), ('PORK_TROTTER', 'PIG'),
  ('PORK_SPARE_RIBS', 'PIG'), ('PORK_JOWL', 'PIG'), ('PORK_NECK', 'PIG'), ('PORK_LIVER', 'PIG'),
  ('PORK_HEART', 'PIG'),
  ('CHICKEN_BREAST', 'CHICKEN'), ('CHICKEN_THIGH', 'CHICKEN'), ('CHICKEN_DRUMSTICK', 'CHICKEN'),
  ('CHICKEN_WING', 'CHICKEN'), ('CHICKEN_LEG', 'CHICKEN'), ('CHICKEN_BACK', 'CHICKEN'),
  ('CHICKEN_NECK', 'CHICKEN'), ('CHICKEN_FEET', 'CHICKEN'), ('CHICKEN_LIVER', 'CHICKEN'),
  ('CHICKEN_HEART', 'CHICKEN'), ('CHICKEN_GIZZARD', 'CHICKEN'),
  ('LAMB_LEG', 'LAMB'), ('LAMB_SHOULDER', 'LAMB'), ('LAMB_LOIN', 'LAMB'), ('LAMB_RACK', 'LAMB'),
  ('LAMB_BREAST', 'LAMB'), ('LAMB_SHANK', 'LAMB'), ('LAMB_NECK', 'LAMB');

ALTER TABLE animal ADD FOREIGN KEY (species) REFERENCES animal_type (name);
ALTER TABLE part ADD FOREIGN KEY (part_type) REFERENCES part_type (name);
ALTER TABLE tray ADD FOREIGN KEY (part_type) REFERENCES part_type (name);

-- ------------------------------------------------------------- 1. Country (origin)

-- ISO 3166-1 alpha-2 codes.
CREATE TABLE country
(
  code CHAR(2) PRIMARY KEY,
  name VARCHAR(60) NOT NULL UNIQUE
);

INSERT INTO country (code, name) VALUES
  ('DK', 'Denmark'), ('DE', 'Germany'), ('SE', 'Sweden'), ('NO', 'Norway'), ('FI', 'Finland'),
  ('IS', 'Iceland'), ('PL', 'Poland'), ('NL', 'Netherlands'), ('BE', 'Belgium'),
  ('GB', 'United Kingdom'), ('IE', 'Ireland'), ('FR', 'France'), ('ES', 'Spain'),
  ('PT', 'Portugal'), ('IT', 'Italy'), ('AT', 'Austria'), ('CH', 'Switzerland'),
  ('CZ', 'Czechia'), ('HU', 'Hungary'), ('RO', 'Romania'), ('LT', 'Lithuania'),
  ('LV', 'Latvia'), ('EE', 'Estonia'), ('US', 'United States'), ('CA', 'Canada'),
  ('MX', 'Mexico'), ('UY', 'Uruguay'), ('AR', 'Argentina'), ('BR', 'Brazil'), ('CL', 'Chile'),
  ('PY', 'Paraguay'), ('NZ', 'New Zealand'), ('AU', 'Australia'), ('ZA', 'South Africa'),
  ('CN', 'China'), ('TH', 'Thailand');

ALTER TABLE animal ADD COLUMN origin_code CHAR(2) REFERENCES country (code);

UPDATE animal a
SET origin_code = COALESCE(
    (SELECT c.code FROM country c WHERE LOWER(c.name) = LOWER(TRIM(a.origin))),
    CASE WHEN LOWER(TRIM(a.origin)) IN ('england', 'scotland', 'wales', 'uk', 'great britain')
         THEN 'GB' END)
WHERE a.origin IS NOT NULL;

DO $$
DECLARE unknown TEXT;
BEGIN
  SELECT string_agg(DISTINCT origin, ', ') INTO unknown
  FROM animal WHERE origin IS NOT NULL AND origin_code IS NULL;
  IF unknown IS NOT NULL THEN
    RAISE EXCEPTION 'Origins without a country: %', unknown;
  END IF;
END $$;

ALTER TABLE animal DROP COLUMN origin;

-- --------------------------------------------------------------------- Destination

CREATE TABLE destination
(
  destination_id INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  name           VARCHAR(255) NOT NULL UNIQUE
);

INSERT INTO destination (name)
SELECT DISTINCT destination FROM product WHERE destination IS NOT NULL ORDER BY destination;

ALTER TABLE product ADD COLUMN destination_id INTEGER REFERENCES destination (destination_id);

UPDATE product p
SET destination_id = d.destination_id
FROM destination d
WHERE d.name = p.destination;

-- ------------------------------------------------------------- 3. Product subtypes

-- (product_id, product_category) lets each subtype table point at a product of
-- exactly its own category, so a product can never be in both subtype tables.
ALTER TABLE product ADD CHECK (product_category IN ('HALF_ANIMAL_PRODUCT', 'REPACK_PRODUCT'));
ALTER TABLE product ADD UNIQUE (product_id, product_category);

CREATE TABLE half_animal_product
(
  product_id       INTEGER PRIMARY KEY,
  product_category VARCHAR(30) NOT NULL DEFAULT 'HALF_ANIMAL_PRODUCT'
                   CHECK (product_category = 'HALF_ANIMAL_PRODUCT'),
  animal_type      VARCHAR(20) NOT NULL REFERENCES animal_type (name),
  FOREIGN KEY (product_id, product_category)
    REFERENCES product (product_id, product_category) ON DELETE CASCADE
);

CREATE TABLE repack_product
(
  product_id       INTEGER PRIMARY KEY,
  product_category VARCHAR(30) NOT NULL DEFAULT 'REPACK_PRODUCT'
                   CHECK (product_category = 'REPACK_PRODUCT'),
  part_type        VARCHAR(40) NOT NULL REFERENCES part_type (name),
  quantity         INTEGER     NOT NULL CHECK (quantity > 0),
  FOREIGN KEY (product_id, product_category)
    REFERENCES product (product_id, product_category) ON DELETE CASCADE
);

INSERT INTO half_animal_product (product_id, animal_type)
SELECT product_id, animal_type FROM product WHERE product_category = 'HALF_ANIMAL_PRODUCT';

INSERT INTO repack_product (product_id, part_type, quantity)
SELECT product_id, part_type, quantity FROM product WHERE product_category = 'REPACK_PRODUCT';

ALTER TABLE product
  DROP COLUMN destination,
  DROP COLUMN animal_type,
  DROP COLUMN part_type,
  DROP COLUMN quantity;

-- ------------------------------------------------------------------------- Indexes

-- (species, arrival_time) also serves queries on species alone.
CREATE INDEX idx_animal_species_arrival ON animal (species, arrival_time);
CREATE INDEX idx_animal_origin_arrival ON animal (origin_code, arrival_time);
CREATE INDEX idx_animal_arrival ON animal (arrival_time);
CREATE INDEX idx_animal_registration ON animal (registration_time);
CREATE INDEX idx_tray_part_type ON tray (part_type);
CREATE INDEX idx_product_destination ON product (destination_id);

COMMIT;
