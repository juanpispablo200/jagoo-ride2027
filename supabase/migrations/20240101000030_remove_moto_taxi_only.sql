-- Migración 030: Proyecto exclusivo para Taxis (eliminar categoría Moto)
-- Elimina tarifas de moto, normaliza registros históricos a 'taxi' y bloquea futuros registros de moto.

DELETE FROM public.fare_config
WHERE vehicle_type = 'moto'::public.vehicle_type;

UPDATE public.drivers
SET vehicle_type = 'taxi'::public.vehicle_type
WHERE vehicle_type = 'moto'::public.vehicle_type;

UPDATE public.trips
SET vehicle_type = 'taxi'::public.vehicle_type
WHERE vehicle_type = 'moto'::public.vehicle_type;

ALTER TABLE public.fare_config
    DROP CONSTRAINT IF EXISTS chk_fare_config_taxi_only;
ALTER TABLE public.fare_config
    ADD CONSTRAINT chk_fare_config_taxi_only
    CHECK (vehicle_type <> 'moto'::public.vehicle_type);

ALTER TABLE public.drivers
    DROP CONSTRAINT IF EXISTS chk_drivers_taxi_only;
ALTER TABLE public.drivers
    ADD CONSTRAINT chk_drivers_taxi_only
    CHECK (vehicle_type <> 'moto'::public.vehicle_type);

ALTER TABLE public.trips
    DROP CONSTRAINT IF EXISTS chk_trips_taxi_only;
ALTER TABLE public.trips
    ADD CONSTRAINT chk_trips_taxi_only
    CHECK (vehicle_type <> 'moto'::public.vehicle_type);
