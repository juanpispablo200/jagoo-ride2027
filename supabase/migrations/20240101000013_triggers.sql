-- Todos los triggers y sus funciones de soporte

-- ══════════════════════════════════════════════════
-- 1. Función base para actualizar updated_at en todas las tablas
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger en profiles
CREATE TRIGGER profiles_updated_at
    BEFORE UPDATE ON public.profiles
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en drivers
CREATE TRIGGER drivers_updated_at
    BEFORE UPDATE ON public.drivers
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en trips
CREATE TRIGGER trips_updated_at
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en wallets
CREATE TRIGGER wallets_updated_at
    BEFORE UPDATE ON public.wallets
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- Trigger en reports
CREATE TRIGGER reports_updated_at
    BEFORE UPDATE ON public.reports
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

-- ══════════════════════════════════════════════════
-- 2. Crear profile + wallet automáticamente al registrar usuario
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION public.handle_new_user()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    -- Crear perfil con datos básicos del signup (email metadata)
    INSERT INTO public.profiles (id, full_name, phone, role)
    VALUES (
        NEW.id,
        COALESCE(NEW.raw_user_meta_data->>'full_name', ''),
        NULLIF(NEW.raw_user_meta_data->>'phone', ''),
        COALESCE(NULLIF(NEW.raw_user_meta_data->>'role', '')::public.user_role, 'passenger'::public.user_role)
    )
    ON CONFLICT (id) DO NOTHING;

    -- Crear wallet
    INSERT INTO public.wallets (profile_id)
    VALUES (NEW.id)
    ON CONFLICT (profile_id) DO NOTHING;

    RETURN NEW;
END;
$$;

CREATE TRIGGER on_auth_user_created
    AFTER INSERT ON auth.users
    FOR EACH ROW EXECUTE FUNCTION handle_new_user();

-- ══════════════════════════════════════════════════
-- 3. Actualizar rating promedio del conductor cuando se agrega calificación
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION update_driver_avg_rating()
RETURNS TRIGGER AS $$
DECLARE
    v_driver_id UUID;
    v_avg       NUMERIC(3,2);
BEGIN
    -- Encontrar el driver_id del rated_id
    SELECT id INTO v_driver_id
    FROM public.drivers
    WHERE profile_id = NEW.rated_id;

    IF v_driver_id IS NOT NULL THEN
        SELECT ROUND(AVG(stars)::NUMERIC, 2) INTO v_avg
        FROM public.ratings
        WHERE rated_id = NEW.rated_id;

        UPDATE public.drivers
        SET avg_rating = v_avg
        WHERE id = v_driver_id;
    END IF;

    RETURN NEW;
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

CREATE TRIGGER on_rating_inserted
    AFTER INSERT ON public.ratings
    FOR EACH ROW EXECUTE FUNCTION update_driver_avg_rating();

-- ══════════════════════════════════════════════════
-- 4. Incrementar total_trips del conductor al completar viaje
--    y fijar completed_at
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION on_trip_completed()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'completed' AND OLD.status != 'completed' THEN
        UPDATE public.drivers
        SET total_trips = total_trips + 1
        WHERE id = NEW.driver_id;

        NEW.completed_at = NOW();
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_completed_trigger
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION on_trip_completed();

-- ══════════════════════════════════════════════════
-- 5. Fijar timestamps por cambio de estado del viaje
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION set_trip_status_timestamps()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.status = 'accepted'       AND OLD.status = 'requested'      THEN NEW.accepted_at       = NOW(); END IF;
    IF NEW.status = 'driver_arrived' AND OLD.status = 'accepted'       THEN NEW.driver_arrived_at = NOW(); END IF;
    IF NEW.status = 'in_progress'    AND OLD.status = 'driver_arrived' THEN NEW.started_at        = NOW(); END IF;
    IF NEW.status = 'cancelled'                                         THEN NEW.cancelled_at      = NOW(); END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trip_status_timestamps
    BEFORE UPDATE ON public.trips
    FOR EACH ROW EXECUTE FUNCTION set_trip_status_timestamps();

-- ══════════════════════════════════════════════════
-- 6. Impedir que conductor no aprobado se ponga en línea
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION enforce_driver_online_status()
RETURNS TRIGGER AS $$
BEGIN
    IF NEW.is_online = TRUE AND NEW.status != 'approved' THEN
        RAISE EXCEPTION 'El conductor debe estar aprobado para ponerse en línea';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER check_driver_online_status
    BEFORE UPDATE ON public.drivers
    FOR EACH ROW EXECUTE FUNCTION enforce_driver_online_status();
