-- Seed: tarifas iniciales para Taxi y Moto (ciudad de Loja, Ecuador — USD)
INSERT INTO public.fare_config (vehicle_type, base_fare, per_km, per_minute, minimum_fare)
VALUES
    ('taxi', 1.50, 0.70, 0.12, 3.00),
    ('moto', 1.00, 0.50, 0.08, 2.00)
ON CONFLICT (vehicle_type) DO NOTHING;
