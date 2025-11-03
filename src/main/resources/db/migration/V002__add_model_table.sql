-- Создаём сущность Model и переводим model_year на FK model_id

-- На всякий случай включим uuid генератор (если не включён)
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1) Новая таблица model
CREATE TABLE IF NOT EXISTS model (
    id UUID PRIMARY KEY,
    manufacturer_id UUID NOT NULL REFERENCES manufacturer(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    CONSTRAINT uq_model_manufacturer_name UNIQUE (manufacturer_id, name)
);

-- 2) Добавим колонку model_id в model_year (временно NULL)
ALTER TABLE model_year ADD COLUMN IF NOT EXISTS model_id UUID;

-- 3) Наполним model уникальными парами (make_id, model_name)
INSERT INTO model (id, manufacturer_id, name)
SELECT DISTINCT uuid_generate_v4(), my.make_id, my.model_name
FROM model_year my
LEFT JOIN model m
  ON m.manufacturer_id = my.make_id AND lower(m.name) = lower(my.model_name)
WHERE m.id IS NULL;

-- 4) Проставим FK в model_year
UPDATE model_year my
SET model_id = m.id
FROM model m
WHERE m.manufacturer_id = my.make_id
  AND lower(m.name) = lower(my.model_name)
  AND my.model_id IS NULL;

-- 5) Сделаем model_id NOT NULL и заведём связи/уникальность
ALTER TABLE model_year ALTER COLUMN model_id SET NOT NULL;

-- Снесём старый уникальный ключ (make_id, model_name, year)
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_model_year') THEN
        ALTER TABLE model_year DROP CONSTRAINT uq_model_year;
    END IF;
END $$;

-- Новый уникальный ключ (model_id, year)
ALTER TABLE model_year
    ADD CONSTRAINT uq_model_year UNIQUE (model_id, year);

-- 6) Индексы
DROP INDEX IF EXISTS idx_model_year_model_name;
CREATE INDEX IF NOT EXISTS idx_model_year_model_id ON model_year(model_id);

-- 7) FK на model_id
ALTER TABLE model_year
    DROP CONSTRAINT IF EXISTS fk_model_year_make,
    ADD CONSTRAINT fk_model_year_model FOREIGN KEY (model_id) REFERENCES model(id) ON DELETE CASCADE;

-- 8) Уберём legacy-колонки
ALTER TABLE model_year DROP COLUMN IF EXISTS make_id;
ALTER TABLE model_year DROP COLUMN IF EXISTS model_name;
