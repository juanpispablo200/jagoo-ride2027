-- Fase 4: Índices compuestos de rendimiento e idempotencia de pagos

-- 1. Idempotencia a nivel de DB: un viaje no puede generar dos cobros ni dos ganancias
CREATE UNIQUE INDEX IF NOT EXISTS idx_wallet_tx_unique_trip_settlement
    ON public.wallet_transactions(trip_id, type)
    WHERE trip_id IS NOT NULL AND type IN ('trip_payment', 'trip_earning');

-- 2. Consultas frecuentes de viajes por conductor/estado y por pasajero/fecha
CREATE INDEX IF NOT EXISTS idx_trips_driver_status
    ON public.trips(driver_id, status)
    WHERE driver_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_trips_passenger_requested
    ON public.trips(passenger_id, requested_at DESC);

-- 3. Búsqueda de conductores en línea por tipo de vehículo y última actualización GPS
CREATE INDEX IF NOT EXISTS idx_drivers_online_type_updated
    ON public.drivers(vehicle_type, location_updated_at DESC)
    WHERE is_online = TRUE AND status = 'approved';

-- 4. Seguimiento de asignaciones por viaje y respuesta
CREATE INDEX IF NOT EXISTS idx_trip_assignments_trip_response
    ON public.trip_assignments(trip_id, response);

-- 5. Constraints de integridad de tarifas en trips
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'trips_fares_non_negative'
    ) THEN
        ALTER TABLE public.trips
            ADD CONSTRAINT trips_fares_non_negative
            CHECK (
                (calculated_fare IS NULL OR calculated_fare >= 0)
                AND (final_fare IS NULL OR final_fare >= 0)
            );
    END IF;
END $$;
