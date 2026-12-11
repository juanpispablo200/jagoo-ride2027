-- Agrega categoría real 'taxi_plus' para separar Taxi normal de Taxi Plus con tarifa y conductores propios
ALTER TYPE public.vehicle_type ADD VALUE IF NOT EXISTS 'taxi_plus';

-- Tarifa inicial para Taxi Plus (Loja, Ecuador - USD)
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES ('taxi_plus', 2.00, 0.85, 0.15, 3.50)
ON CONFLICT (vehicle_type) DO NOTHING;
