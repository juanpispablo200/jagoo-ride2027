-- Sistema de calificaciones de 1 a 10 estrellas para pasajeros y conductores
-- Todos inician en 10.00 estrellas y las malas reseñas reducen el promedio automáticamente.

-- 1) Ampliar la restricción CHECK de ratings.stars de 1..5 a 1..10
DO $$
DECLARE
    v_constraint_name TEXT;
BEGIN
    SELECT conname
    INTO v_constraint_name
    FROM pg_constraint
    WHERE conrelid = 'public.ratings'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%stars%';

    IF v_constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE public.ratings DROP CONSTRAINT %I', v_constraint_name);
    END IF;
END $$;

ALTER TABLE public.ratings
    ADD CONSTRAINT ratings_stars_check CHECK (stars BETWEEN 1 AND 10);

-- 2) Ampliar precisión de avg_rating a NUMERIC(4,2) (para soportar 10.00) y fijar DEFAULT 10.00
ALTER TABLE public.profiles
    ALTER COLUMN avg_rating TYPE NUMERIC(4,2),
    ALTER COLUMN avg_rating SET DEFAULT 10.00;

ALTER TABLE public.drivers
    ALTER COLUMN avg_rating TYPE NUMERIC(4,2),
    ALTER COLUMN avg_rating SET DEFAULT 10.00;

-- 3) Inicializar en 10.00 a todos los usuarios y conductores que aún no tienen calificaciones
UPDATE public.profiles
SET avg_rating = 10.00
WHERE id NOT IN (SELECT DISTINCT rated_id FROM public.ratings);

UPDATE public.drivers
SET avg_rating = 10.00
WHERE profile_id NOT IN (SELECT DISTINCT rated_id FROM public.ratings);

-- 4) Recalcular promedio partiendo desde la base inicial de 10.00 estrellas:
--    - Con 10 estrellas se mantiene en 10.00
--    - Con reseñas bajas (ej. maltrato, exceso de velocidad, uso de teléfono) baja progresivamente
CREATE OR REPLACE FUNCTION public.update_avg_rating_on_insert()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_avg NUMERIC(4,2);
BEGIN
    SELECT ROUND(((10.00 + SUM(stars)) / (1 + COUNT(*)))::NUMERIC, 2)
    INTO v_avg
    FROM public.ratings
    WHERE rated_id = NEW.rated_id;

    UPDATE public.profiles
    SET avg_rating = COALESCE(v_avg, 10.00)
    WHERE id = NEW.rated_id;

    UPDATE public.drivers
    SET avg_rating = COALESCE(v_avg, 10.00)
    WHERE profile_id = NEW.rated_id;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ratings_update_avg ON public.ratings;
CREATE TRIGGER trg_ratings_update_avg
    AFTER INSERT OR UPDATE ON public.ratings
    FOR EACH ROW
    EXECUTE FUNCTION public.update_avg_rating_on_insert();
