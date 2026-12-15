-- ============================================================================
-- Script de verificación end-to-end — FASE 1 (Supabase SQL Editor)
-- Seguro de ejecutar: envuelto en BEGIN ... ROLLBACK (no deja datos de prueba).
-- Prerrequisito: tener aplicadas las migraciones 001 a 028.
-- ============================================================================

BEGIN;

DO $$
DECLARE
    v_admin_id      UUID;
    v_passenger_id  UUID;
    v_driver_prof   UUID;
    v_driver_id     UUID;
    v_trip_bal_id   UUID;
    v_trip_cash_id  UUID;
    v_pin_bal       TEXT;
    v_pin_cash      TEXT;
    v_topup_id      UUID;
    v_withdraw_id   UUID;
    v_res           JSONB;
    v_bal           NUMERIC(12,2);
    v_owed          NUMERIC(12,2);
    v_avg           NUMERIC(4,2);
    v_neg_count     INTEGER;
    v_blocked       BOOLEAN := FALSE;
BEGIN
    -- 0) Obtener usuarios reales existentes (1 admin, 1 pasajero, 1 conductor)
    SELECT id INTO v_admin_id FROM public.profiles WHERE role = 'admin' LIMIT 1;
    SELECT id INTO v_passenger_id FROM public.profiles WHERE role = 'passenger' LIMIT 1;
    SELECT d.id, d.profile_id INTO v_driver_id, v_driver_prof
    FROM public.drivers d
    JOIN public.profiles p ON p.id = d.profile_id
    WHERE d.status = 'approved'
    LIMIT 1;

    IF v_admin_id IS NULL OR v_passenger_id IS NULL OR v_driver_id IS NULL THEN
        RAISE EXCEPTION 'Se requiere al menos 1 admin, 1 pasajero y 1 conductor aprobado en BD para correr esta prueba.';
    END IF;

    -- Asegurar wallets limpias dentro de la transacción de prueba
    INSERT INTO public.wallets (profile_id, balance, lifetime_earned, commission_owed)
    VALUES (v_passenger_id, 0, 0, 0) ON CONFLICT (profile_id) DO UPDATE SET balance = 0, commission_owed = 0;

    INSERT INTO public.wallets (profile_id, balance, lifetime_earned, commission_owed)
    VALUES (v_driver_prof, 0, 0, 0) ON CONFLICT (profile_id) DO UPDATE SET balance = 0, commission_owed = 0;

    -- ========================================================================
    -- PRUEBA 1: Recarga (approve_recharge) + idempotencia + rechazo
    -- ========================================================================
    INSERT INTO public.top_up_requests (user_id, amount, method, reference, status)
    VALUES (v_passenger_id, 25.00, 'transferencia', 'TEST-REF-001', 'pending')
    RETURNING id INTO v_topup_id;

    v_res := public.approve_recharge(v_topup_id, v_admin_id);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ approve_recharge: %', v_res;
    END IF;

    -- Idempotencia: segunda llamada debe fallar o rechazar doble aprobación
    BEGIN
        PERFORM public.approve_recharge(v_topup_id, v_admin_id);
        RAISE EXCEPTION 'FALLÓ idempotencia: permitió aprobar dos veces';
    EXCEPTION WHEN OTHERS THEN
        NULL; -- Esperado
    END;

    SELECT balance INTO v_bal FROM public.wallets WHERE profile_id = v_passenger_id;
    IF v_bal <> 25.00 THEN
        RAISE EXCEPTION 'FALLÓ saldo tras recarga: esperado 25.00, actual %', v_bal;
    END IF;
    RAISE NOTICE '[OK] Prueba 1: Recarga aprobada ($25.00) e idempotente.';

    -- ========================================================================
    -- PRUEBA 2: PIN de viaje (verify_trip_pin) y bloqueo directo desde cliente
    -- ========================================================================
    INSERT INTO public.trips (
        passenger_id, driver_id, vehicle_type, status,
        origin_lat, origin_lng, origin_address,
        destination_lat, destination_lng, destination_address,
        calculated_fare, payment_method
    ) VALUES (
        v_passenger_id, v_driver_id, 'taxi', 'driver_arrived',
        -3.9985, -79.2047, 'Parque Central',
        -4.0050, -79.2010, 'Terminal Terrestre',
        10.00, 'balance'
    )
    RETURNING id, pin_code INTO v_trip_bal_id, v_pin_bal;

    -- Simular sesión de conductor autenticado para probar trigger + RPC
    PERFORM set_config('request.jwt.claims', json_build_object('role', 'authenticated', 'sub', v_driver_prof::text)::text, true);
    SET LOCAL ROLE authenticated;

    -- 2a) Intentar saltarse el PIN con UPDATE directo debe ser BLOQUEADO por protect_trip_fields_and_pin
    BEGIN
        UPDATE public.trips SET status = 'in_progress' WHERE id = v_trip_bal_id;
    EXCEPTION WHEN OTHERS THEN
        v_blocked := TRUE;
    END;
    IF NOT v_blocked THEN
        RAISE EXCEPTION 'FALLÓ seguridad: cliente pudo pasar a in_progress sin verificar PIN';
    END IF;

    -- 2b) PIN incorrecto debe fallar limpiamente
    v_res := public.verify_trip_pin(v_trip_bal_id, '0000');
    IF v_pin_bal <> '0000' AND (v_res->>'success')::BOOLEAN IS TRUE THEN
        RAISE EXCEPTION 'FALLÓ verify_trip_pin: aceptó PIN incorrecto';
    END IF;

    -- 2c) PIN correcto debe pasar a in_progress sin ser bloqueado por protect_trip_fields_and_pin
    v_res := public.verify_trip_pin(v_trip_bal_id, v_pin_bal);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ verify_trip_pin con PIN correcto: %', v_res;
    END IF;

    RESET ROLE;
    RAISE NOTICE '[OK] Prueba 2: PIN bloquea bypass directo y verify_trip_pin() funciona como conductor.';

    -- ========================================================================
    -- PRUEBA 3: Pago en efectivo (commission_owed con saldo $0) + pago con saldo
    -- ========================================================================
    -- 3a) Viaje en efectivo sin PIN verificado debe ser rechazado
    INSERT INTO public.trips (
        passenger_id, driver_id, vehicle_type, status,
        origin_lat, origin_lng, origin_address,
        destination_lat, destination_lng, destination_address,
        calculated_fare, payment_method
    ) VALUES (
        v_passenger_id, v_driver_id, 'moto', 'driver_arrived',
        -3.9985, -79.2047, 'Centro',
        -4.0010, -79.2020, 'La Pradera',
        10.00, 'cash'
    )
    RETURNING id, pin_code INTO v_trip_cash_id, v_pin_cash;

    PERFORM set_config('request.jwt.claims', '{"role":"service_role"}', true);
    v_res := public.process_trip_payment(v_trip_cash_id, 'cash', 10.00);
    IF (v_res->>'success')::BOOLEAN IS TRUE THEN
        RAISE EXCEPTION 'FALLÓ seguridad: process_trip_payment aceptó viaje sin PIN/in_progress';
    END IF;

    -- Verificar PIN del viaje cash y liquidar con saldo conductor = $0.00 -> debe acumular commission_owed = $1.50 (15%)
    UPDATE public.trips SET pin_verified = TRUE, status = 'in_progress' WHERE id = v_trip_cash_id;
    v_res := public.process_trip_payment(v_trip_cash_id, 'cash', 10.00);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ pago cash: %', v_res;
    END IF;
    UPDATE public.trips SET status = 'completed', final_fare = 10.00 WHERE id = v_trip_cash_id;

    SELECT balance, commission_owed INTO v_bal, v_owed FROM public.wallets WHERE profile_id = v_driver_prof;
    IF v_bal <> 0.00 OR v_owed <= 0.00 THEN
        RAISE EXCEPTION 'FALLÓ contabilidad cash: balance=%, commission_owed=%', v_bal, v_owed;
    END IF;

    -- 3b) Liquidar viaje con saldo ($10.00) -> pasajero paga $10, conductor recibe neto - commission_owed anterior
    v_res := public.process_trip_payment(v_trip_bal_id, 'balance', 10.00);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ pago balance: %', v_res;
    END IF;
    UPDATE public.trips SET status = 'completed', final_fare = 10.00 WHERE id = v_trip_bal_id;

    SELECT balance, commission_owed INTO v_bal, v_owed FROM public.wallets WHERE profile_id = v_driver_prof;
    IF v_owed <> 0.00 OR v_bal <= 0.00 THEN
        RAISE EXCEPTION 'FALLÓ liquidación de commission_owed: balance=%, owed=%', v_bal, v_owed;
    END IF;

    -- 3c) Validar tarifa <= 0 rechazada
    v_res := public.process_trip_payment(v_trip_bal_id, 'balance', 0);
    IF (v_res->>'success')::BOOLEAN IS TRUE THEN
        RAISE EXCEPTION 'FALLÓ validación: permitió tarifa <= 0';
    END IF;

    RAISE NOTICE '[OK] Prueba 3: Pago cash (commission_owed) + pago balance + bloqueo PIN/tarifa<=0 OK.';

    -- ========================================================================
    -- PRUEBA 4: Calificación de 10 estrellas desde usuario autenticado
    -- ========================================================================
    PERFORM set_config('request.jwt.claims', json_build_object('role', 'authenticated', 'sub', v_passenger_id::text)::text, true);
    SET LOCAL ROLE authenticated;

    INSERT INTO public.ratings (trip_id, rater_id, rated_id, stars, comment)
    VALUES (v_trip_bal_id, v_passenger_id, v_driver_prof, 10, 'Excelente servicio');

    RESET ROLE;

    SELECT avg_rating INTO v_avg FROM public.drivers WHERE id = v_driver_id;
    IF v_avg IS NULL OR v_avg < 1 OR v_avg > 10 THEN
        RAISE EXCEPTION 'FALLÓ avg_rating tras calificación 10★: %', v_avg;
    END IF;
    RAISE NOTICE '[OK] Prueba 4: Calificación 10★ guardada y promedio recalculado (%) sin bloqueo de trigger.', v_avg;

    -- ========================================================================
    -- PRUEBA 5: Retiro de conductor (request_withdrawal + reject_withdrawal + mark_withdrawal_paid)
    -- ========================================================================
    PERFORM set_config('request.jwt.claims', json_build_object('role', 'authenticated', 'sub', v_driver_prof::text)::text, true);
    SET LOCAL ROLE authenticated;

    v_res := public.request_withdrawal(5.00, 'Banco Pichincha', 'ahorros', '2200112233', '1104567890');
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ request_withdrawal: %', v_res;
    END IF;
    v_withdraw_id := (v_res->>'id')::UUID;

    RESET ROLE;
    PERFORM set_config('request.jwt.claims', '{"role":"service_role"}', true);

    -- Rechazar retiro devuelve el saldo
    v_res := public.reject_withdrawal(v_withdraw_id, 'Prueba de reverso', v_admin_id);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ reject_withdrawal: %', v_res;
    END IF;

    -- Solicitar de nuevo y marcar como pagado
    PERFORM set_config('request.jwt.claims', json_build_object('role', 'authenticated', 'sub', v_driver_prof::text)::text, true);
    SET LOCAL ROLE authenticated;
    v_res := public.request_withdrawal(5.00, 'Banco Pichincha', 'ahorros', '2200112233', '1104567890');
    v_withdraw_id := (v_res->>'id')::UUID;
    RESET ROLE;

    PERFORM set_config('request.jwt.claims', '{"role":"service_role"}', true);
    v_res := public.mark_withdrawal_paid(v_withdraw_id, 'admin-payouts/test-receipt.jpg', v_admin_id);
    IF (v_res->>'success')::BOOLEAN IS NOT TRUE THEN
        RAISE EXCEPTION 'FALLÓ mark_withdrawal_paid: %', v_res;
    END IF;

    -- Verificar que ningún wallet_transactions insertado tenga amount < 0
    SELECT COUNT(*) INTO v_neg_count FROM public.wallet_transactions WHERE amount < 0;
    IF v_neg_count > 0 THEN
        RAISE EXCEPTION 'FALLÓ convención de signo: hay % movimientos con amount < 0', v_neg_count;
    END IF;

    RAISE NOTICE '[OK] Prueba 5: Retiro, reverso, pago y convención amount >= 0 verificados.';
    RAISE NOTICE '=== TODAS LAS PRUEBAS DE FASE 1 PASARON EXITOSAMENTE ===';
END $$;

ROLLBACK;
