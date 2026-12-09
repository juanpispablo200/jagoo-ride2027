-- Crear todos los ENUMs del dominio
-- Uso de bloques DO para idempotencia en entornos que no soportan
-- CREATE TYPE ... IF NOT EXISTS (Postgres >= 9.1 lo soporta directamente,
-- pero el bloque DO garantiza compatibilidad)

DO $$ BEGIN
    CREATE TYPE user_role AS ENUM ('passenger', 'driver', 'admin');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE driver_status AS ENUM ('pending', 'approved', 'blocked');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE vehicle_type AS ENUM ('taxi', 'moto');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE trip_status AS ENUM (
        'requested',
        'accepted',
        'driver_arrived',
        'in_progress',
        'completed',
        'cancelled'
    );
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE payment_method AS ENUM ('cash', 'balance');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE transaction_type AS ENUM (
        'credit',
        'debit',
        'trip_payment',
        'trip_earning',
        'top_up',
        'refund',
        'cancellation_fee'
    );
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE report_status AS ENUM ('open', 'in_review', 'resolved', 'dismissed');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;

DO $$ BEGIN
    CREATE TYPE report_type AS ENUM ('driver', 'passenger', 'trip', 'other');
EXCEPTION WHEN duplicate_object THEN NULL;
END $$;
