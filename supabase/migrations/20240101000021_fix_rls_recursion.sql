-- Corrige recursión infinita en políticas RLS entre profiles, drivers y trips

CREATE OR REPLACE FUNCTION public.user_role()
RETURNS public.user_role
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT role FROM public.profiles WHERE id = auth.uid();
$$;

CREATE OR REPLACE FUNCTION public.current_driver_id()
RETURNS UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT id FROM public.drivers WHERE profile_id = auth.uid() LIMIT 1;
$$;

CREATE OR REPLACE FUNCTION public.driver_current_status(p_driver_id UUID)
RETURNS public.driver_status
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT status FROM public.drivers WHERE id = p_driver_id;
$$;

CREATE OR REPLACE FUNCTION public.passenger_active_driver_ids()
RETURNS SETOF UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT driver_id FROM public.trips
    WHERE passenger_id = auth.uid()
      AND driver_id IS NOT NULL
      AND status IN ('accepted', 'driver_arrived', 'in_progress');
$$;

CREATE OR REPLACE FUNCTION public.passenger_active_driver_profile_ids()
RETURNS SETOF UUID
LANGUAGE sql
STABLE
SECURITY DEFINER
SET search_path = public
AS $$
    SELECT d.profile_id
    FROM public.drivers d
    JOIN public.trips t ON t.driver_id = d.id
    WHERE t.passenger_id = auth.uid()
      AND t.status IN ('accepted', 'driver_arrived', 'in_progress');
$$;

GRANT EXECUTE ON FUNCTION public.user_role() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.current_driver_id() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.driver_current_status(UUID) TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.passenger_active_driver_ids() TO authenticated, anon;
GRANT EXECUTE ON FUNCTION public.passenger_active_driver_profile_ids() TO authenticated, anon;

-- Recrear políticas sin recursión
DROP POLICY IF EXISTS "profiles: pasajero ve perfil básico de conductor en viaje activo" ON public.profiles;
CREATE POLICY "profiles: pasajero ve perfil básico de conductor en viaje activo"
    ON public.profiles FOR SELECT
    USING (
        public.user_role() = 'passenger'
        AND id IN (SELECT public.passenger_active_driver_profile_ids())
    );

DROP POLICY IF EXISTS "drivers: pasajero ve conductor asignado" ON public.drivers;
CREATE POLICY "drivers: pasajero ve conductor asignado"
    ON public.drivers FOR SELECT
    USING (id IN (SELECT public.passenger_active_driver_ids()));

DROP POLICY IF EXISTS "drivers: conductor actualiza su estado" ON public.drivers;
CREATE POLICY "drivers: conductor actualiza su estado"
    ON public.drivers FOR UPDATE
    USING (profile_id = auth.uid())
    WITH CHECK (
        profile_id = auth.uid()
        AND status = public.driver_current_status(drivers.id)
    );

DROP POLICY IF EXISTS "vehicles: conductor ve sus propios vehículos" ON public.vehicles;
CREATE POLICY "vehicles: conductor ve sus propios vehículos"
    ON public.vehicles FOR SELECT
    USING (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "vehicles: conductor inserta sus propios vehículos" ON public.vehicles;
CREATE POLICY "vehicles: conductor inserta sus propios vehículos"
    ON public.vehicles FOR INSERT
    WITH CHECK (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "trips: conductor ve viajes asignados o disponibles" ON public.trips;
CREATE POLICY "trips: conductor ve viajes asignados o disponibles"
    ON public.trips FOR SELECT
    USING (driver_id = public.current_driver_id() OR status = 'requested');

DROP POLICY IF EXISTS "trips: conductor actualiza estado" ON public.trips;
CREATE POLICY "trips: conductor actualiza estado"
    ON public.trips FOR UPDATE
    USING (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "trip_locations: partes del viaje pueden ver" ON public.trip_locations;
CREATE POLICY "trip_locations: partes del viaje pueden ver"
    ON public.trip_locations FOR SELECT
    USING (
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id = public.current_driver_id()
        )
    );

DROP POLICY IF EXISTS "trip_locations: conductor inserta su ubicación" ON public.trip_locations;
CREATE POLICY "trip_locations: conductor inserta su ubicación"
    ON public.trip_locations FOR INSERT
    WITH CHECK (driver_id = public.current_driver_id());

DROP POLICY IF EXISTS "ratings: usuario califica su propio viaje" ON public.ratings;
CREATE POLICY "ratings: usuario califica su propio viaje"
    ON public.ratings FOR INSERT
    WITH CHECK (
        rater_id = auth.uid()
        AND trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id = public.current_driver_id()
        )
    );

-- Permisos base del esquema public para roles de Supabase (RLS sigue controlando qué filas ve cada usuario)
GRANT USAGE ON SCHEMA public TO anon, authenticated, service_role;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO authenticated, service_role;
GRANT SELECT ON public.fare_config TO anon;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO authenticated, service_role;
