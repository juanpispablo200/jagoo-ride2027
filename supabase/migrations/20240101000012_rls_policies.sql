-- Todas las políticas RLS del proyecto

-- ══════════════════════════════════════════════════
-- Función auxiliar: obtener rol del usuario actual
-- ══════════════════════════════════════════════════
CREATE OR REPLACE FUNCTION public.user_role()
RETURNS user_role AS $$
    SELECT role FROM public.profiles WHERE id = auth.uid();
$$ LANGUAGE sql STABLE SECURITY DEFINER;

-- ══════════════════════════════════════════════════
-- profiles
-- ══════════════════════════════════════════════════
CREATE POLICY "profiles: usuario ve su propio perfil"
    ON public.profiles FOR SELECT
    USING (id = auth.uid());

CREATE POLICY "profiles: pasajero ve perfil básico de conductor en viaje activo"
    ON public.profiles FOR SELECT
    USING (
        public.user_role() = 'passenger' AND
        id IN (
            SELECT d.profile_id FROM public.drivers d
            JOIN public.trips t ON t.driver_id = d.id
            WHERE t.passenger_id = auth.uid()
              AND t.status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

CREATE POLICY "profiles: admin ve todos"
    ON public.profiles FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "profiles: usuario edita su propio perfil"
    ON public.profiles FOR UPDATE
    USING (id = auth.uid())
    WITH CHECK (id = auth.uid());

-- ══════════════════════════════════════════════════
-- drivers
-- ══════════════════════════════════════════════════
CREATE POLICY "drivers: conductor ve su propio registro"
    ON public.drivers FOR SELECT
    USING (profile_id = auth.uid());

CREATE POLICY "drivers: pasajero ve conductor asignado"
    ON public.drivers FOR SELECT
    USING (
        id IN (
            SELECT driver_id FROM public.trips
            WHERE passenger_id = auth.uid()
              AND status IN ('accepted', 'driver_arrived', 'in_progress')
        )
    );

CREATE POLICY "drivers: admin ve todos"
    ON public.drivers FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "drivers: conductor actualiza su estado"
    ON public.drivers FOR UPDATE
    USING (profile_id = auth.uid())
    WITH CHECK (
        profile_id = auth.uid() AND
        -- Conductor solo puede cambiar: is_online, current_lat, current_lng, etc.
        -- No puede modificar su propio campo status
        status = (SELECT status FROM public.drivers WHERE id = drivers.id)
    );

CREATE POLICY "drivers: admin puede aprobar/bloquear"
    ON public.drivers FOR UPDATE
    USING (public.user_role() = 'admin');

CREATE POLICY "drivers: conductor inserta su propio registro"
    ON public.drivers FOR INSERT
    WITH CHECK (profile_id = auth.uid());

-- ══════════════════════════════════════════════════
-- vehicles
-- ══════════════════════════════════════════════════
CREATE POLICY "vehicles: conductor ve sus propios vehículos"
    ON public.vehicles FOR SELECT
    USING (
        driver_id IN (
            SELECT id FROM public.drivers WHERE profile_id = auth.uid()
        )
    );

CREATE POLICY "vehicles: admin ve todos"
    ON public.vehicles FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "vehicles: conductor inserta sus propios vehículos"
    ON public.vehicles FOR INSERT
    WITH CHECK (
        driver_id IN (
            SELECT id FROM public.drivers WHERE profile_id = auth.uid()
        )
    );

-- ══════════════════════════════════════════════════
-- trips
-- ══════════════════════════════════════════════════
CREATE POLICY "trips: pasajero ve sus viajes"
    ON public.trips FOR SELECT
    USING (passenger_id = auth.uid());

CREATE POLICY "trips: conductor ve viajes asignados o disponibles"
    ON public.trips FOR SELECT
    USING (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        OR status = 'requested'
    );

CREATE POLICY "trips: admin ve todos"
    ON public.trips FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "trips: pasajero crea viaje"
    ON public.trips FOR INSERT
    WITH CHECK (passenger_id = auth.uid() AND public.user_role() = 'passenger');

CREATE POLICY "trips: pasajero cancela su viaje"
    ON public.trips FOR UPDATE
    USING (passenger_id = auth.uid() AND status = 'requested')
    WITH CHECK (status = 'cancelled');

CREATE POLICY "trips: conductor actualiza estado"
    ON public.trips FOR UPDATE
    USING (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
    );

-- ══════════════════════════════════════════════════
-- trip_locations
-- ══════════════════════════════════════════════════
CREATE POLICY "trip_locations: partes del viaje pueden ver"
    ON public.trip_locations FOR SELECT
    USING (
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid()
               OR driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        )
    );

CREATE POLICY "trip_locations: conductor inserta su ubicación"
    ON public.trip_locations FOR INSERT
    WITH CHECK (
        driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
    );

-- ══════════════════════════════════════════════════
-- ratings
-- ══════════════════════════════════════════════════
CREATE POLICY "ratings: partes del viaje pueden ver"
    ON public.ratings FOR SELECT
    USING (rater_id = auth.uid() OR rated_id = auth.uid());

CREATE POLICY "ratings: usuario califica su propio viaje"
    ON public.ratings FOR INSERT
    WITH CHECK (
        rater_id = auth.uid() AND
        trip_id IN (
            SELECT id FROM public.trips
            WHERE passenger_id = auth.uid() OR
                  driver_id IN (SELECT id FROM public.drivers WHERE profile_id = auth.uid())
        )
    );

-- ══════════════════════════════════════════════════
-- fare_config
-- ══════════════════════════════════════════════════
CREATE POLICY "fare_config: todos pueden leer"
    ON public.fare_config FOR SELECT
    USING (TRUE);

CREATE POLICY "fare_config: solo admin edita"
    ON public.fare_config FOR UPDATE
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- wallets
-- Las actualizaciones de saldo SOLO vía Edge Functions con service_role key.
-- No se otorga UPDATE al usuario final sobre wallets.
-- ══════════════════════════════════════════════════
CREATE POLICY "wallets: usuario ve su propia billetera"
    ON public.wallets FOR SELECT
    USING (profile_id = auth.uid());

CREATE POLICY "wallets: admin ve todas"
    ON public.wallets FOR SELECT
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- wallet_transactions
-- ══════════════════════════════════════════════════
CREATE POLICY "wallet_tx: usuario ve sus transacciones"
    ON public.wallet_transactions FOR SELECT
    USING (
        wallet_id IN (SELECT id FROM public.wallets WHERE profile_id = auth.uid())
    );

CREATE POLICY "wallet_tx: admin ve todas"
    ON public.wallet_transactions FOR SELECT
    USING (public.user_role() = 'admin');

-- ══════════════════════════════════════════════════
-- notifications
-- ══════════════════════════════════════════════════
CREATE POLICY "notifications: usuario ve las suyas"
    ON public.notifications FOR SELECT
    USING (user_id = auth.uid());

CREATE POLICY "notifications: usuario marca como leída"
    ON public.notifications FOR UPDATE
    USING (user_id = auth.uid())
    WITH CHECK (user_id = auth.uid());

-- ══════════════════════════════════════════════════
-- reports
-- ══════════════════════════════════════════════════
CREATE POLICY "reports: usuario ve sus reportes enviados"
    ON public.reports FOR SELECT
    USING (reporter_id = auth.uid());

CREATE POLICY "reports: admin ve todos"
    ON public.reports FOR SELECT
    USING (public.user_role() = 'admin');

CREATE POLICY "reports: usuario autenticado puede crear"
    ON public.reports FOR INSERT
    WITH CHECK (reporter_id = auth.uid());

CREATE POLICY "reports: admin puede actualizar estado"
    ON public.reports FOR UPDATE
    USING (public.user_role() = 'admin');
