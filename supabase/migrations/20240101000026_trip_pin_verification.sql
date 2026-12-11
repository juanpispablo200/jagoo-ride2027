-- Verificación por PIN de 4 dígitos al abordar el viaje (Conductor <-> Pasajero)
ALTER TABLE public.trips
    ADD COLUMN IF NOT EXISTS pin_code VARCHAR(4),
    ADD COLUMN IF NOT EXISTS pin_verified BOOLEAN NOT NULL DEFAULT FALSE;

-- Generar automáticamente un PIN de 4 dígitos al crear un viaje si el pasajero no envió uno propio
CREATE OR REPLACE FUNCTION public.assign_default_trip_pin()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    IF NEW.pin_code IS NULL OR length(trim(NEW.pin_code)) <> 4 THEN
        NEW.pin_code := lpad(floor(random() * 10000)::int::text, 4, '0');
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_trips_assign_pin ON public.trips;
CREATE TRIGGER trg_trips_assign_pin
    BEFORE INSERT ON public.trips
    FOR EACH ROW
    EXECUTE FUNCTION public.assign_default_trip_pin();
