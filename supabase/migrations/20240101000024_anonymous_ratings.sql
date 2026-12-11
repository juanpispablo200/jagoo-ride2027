-- Calificaciones mutuas ANÓNIMAS (conductor <-> pasajero)
-- 1) Agregar promedio de calificación a profiles (para pasajeros)
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS avg_rating NUMERIC(3,2) NOT NULL DEFAULT 5.00;

-- 2) Actualizar trigger de promedio para que recalcule tanto drivers.avg_rating como profiles.avg_rating
CREATE OR REPLACE FUNCTION public.update_avg_rating_on_insert()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_avg NUMERIC(3,2);
BEGIN
    SELECT ROUND(AVG(stars)::NUMERIC, 2)
    INTO v_avg
    FROM public.ratings
    WHERE rated_id = NEW.rated_id;

    UPDATE public.profiles
    SET avg_rating = COALESCE(v_avg, 5.00)
    WHERE id = NEW.rated_id;

    UPDATE public.drivers
    SET avg_rating = COALESCE(v_avg, 5.00)
    WHERE profile_id = NEW.rated_id;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_ratings_update_avg ON public.ratings;
CREATE TRIGGER trg_ratings_update_avg
    AFTER INSERT OR UPDATE ON public.ratings
    FOR EACH ROW
    EXECUTE FUNCTION public.update_avg_rating_on_insert();

-- 3) Garantizar anonimato por RLS: nadie puede leer quién lo calificó (solo admin o el propio autor)
DROP POLICY IF EXISTS "ratings: usuario ve sus propias calificaciones" ON public.ratings;
DROP POLICY IF EXISTS "ratings: calificaciones anonimas solo autor o admin" ON public.ratings;
CREATE POLICY "ratings: calificaciones anonimas solo autor o admin"
    ON public.ratings
    FOR SELECT
    USING (rater_id = auth.uid() OR public.user_role() = 'admin');
