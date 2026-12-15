-- Sistema completo de Billetera: Recargas (Pasajero), Retiros (Conductor),
-- Ajustes globales, Comprobantes privados (receipts) y RPCs transaccionales idempotentes.

-- 1) Extender transaction_type ENUM sin romper tipos existentes
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'withdrawal';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'withdrawal_reversal';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'commission';
ALTER TYPE public.transaction_type ADD VALUE IF NOT EXISTS 'adjustment';

-- 2) Agregar ref_id a wallet_transactions para trazabilidad con recargas/retiros
ALTER TABLE public.wallet_transactions
    ADD COLUMN IF NOT EXISTS ref_id UUID;

CREATE INDEX IF NOT EXISTS idx_wallet_tx_ref_id
    ON public.wallet_transactions(ref_id)
    WHERE ref_id IS NOT NULL;

-- 3) Guardar datos bancarios del conductor en profiles para próximos retiros
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS bank_name           TEXT,
    ADD COLUMN IF NOT EXISTS bank_account_type   TEXT,
    ADD COLUMN IF NOT EXISTS bank_account_number TEXT,
    ADD COLUMN IF NOT EXISTS bank_holder_id      TEXT;

-- 4) Configuración global de billetera (cuentas de Jagoo, mínimo retiro, máximo recarga)
CREATE TABLE IF NOT EXISTS public.wallet_settings (
    id              INTEGER       PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    bank_accounts   JSONB         NOT NULL DEFAULT '[
        {
            "bank": "Banco Pichincha",
            "account_type": "Corriente",
            "account_number": "2200012345",
            "holder_name": "Jagoo Ride Ecuador",
            "holder_id": "1191790001001"
        }
    ]'::jsonb,
    min_withdrawal  NUMERIC(10,2) NOT NULL DEFAULT 5.00 CHECK (min_withdrawal >= 1.00),
    max_recharge    NUMERIC(10,2) NOT NULL DEFAULT 100.00 CHECK (max_recharge >= 5.00),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_by      UUID          REFERENCES public.profiles(id)
);

INSERT INTO public.wallet_settings (id)
VALUES (1)
ON CONFLICT (id) DO NOTHING;

ALTER TABLE public.wallet_settings ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "wallet_settings: autenticados leen" ON public.wallet_settings;
CREATE POLICY "wallet_settings: autenticados leen"
    ON public.wallet_settings FOR SELECT
    TO authenticated
    USING (TRUE);

DROP POLICY IF EXISTS "wallet_settings: solo admin edita" ON public.wallet_settings;
CREATE POLICY "wallet_settings: solo admin edita"
    ON public.wallet_settings FOR ALL
    USING (public.user_role() = 'admin')
    WITH CHECK (public.user_role() = 'admin');

-- 5) Extender top_up_requests (recargas) con referencia, comprobante y auditoría
ALTER TABLE public.top_up_requests
    ADD COLUMN IF NOT EXISTS reference     TEXT,
    ADD COLUMN IF NOT EXISTS receipt_url   TEXT,
    ADD COLUMN IF NOT EXISTS reject_reason TEXT,
    ADD COLUMN IF NOT EXISTS reviewed_by   UUID REFERENCES public.profiles(id),
    ADD COLUMN IF NOT EXISTS reviewed_at   TIMESTAMPTZ;

CREATE INDEX IF NOT EXISTS idx_top_up_requests_created
    ON public.top_up_requests(created_at DESC);

-- Permitir rango dinámico controlado por trigger (manteniendo amount > 0)
DO $$
DECLARE
    v_constraint_name TEXT;
BEGIN
    SELECT conname
    INTO v_constraint_name
    FROM pg_constraint
    WHERE conrelid = 'public.top_up_requests'::regclass
      AND contype = 'c'
      AND pg_get_constraintdef(oid) ILIKE '%amount%';

    IF v_constraint_name IS NOT NULL THEN
        EXECUTE format('ALTER TABLE public.top_up_requests DROP CONSTRAINT %I', v_constraint_name);
    END IF;
END $$;

ALTER TABLE public.top_up_requests
    ADD CONSTRAINT top_up_requests_amount_positive CHECK (amount > 0);

-- Validar rango dinámico de recarga según wallet_settings.max_recharge
CREATE OR REPLACE FUNCTION public.validate_top_up_request_amount()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_max_recharge NUMERIC(10,2);
BEGIN
    SELECT COALESCE(max_recharge, 100.00) INTO v_max_recharge
    FROM public.wallet_settings WHERE id = 1;

    IF NEW.amount IS NULL OR NEW.amount <= 0 OR NEW.amount > COALESCE(v_max_recharge, 100.00) THEN
        RAISE EXCEPTION 'El monto de recarga debe ser mayor a $0 y máximo $%', COALESCE(v_max_recharge, 100.00);
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_validate_top_up_request ON public.top_up_requests;
CREATE TRIGGER trg_validate_top_up_request
    BEFORE INSERT ON public.top_up_requests
    FOR EACH ROW EXECUTE FUNCTION public.validate_top_up_request_amount();

-- Asegurar que el usuario solo cree recargas en estado 'pending' y no pueda modificarlas luego
DROP POLICY IF EXISTS "top_up: usuario crea solicitud" ON public.top_up_requests;
CREATE POLICY "top_up: usuario crea solicitud"
    ON public.top_up_requests FOR INSERT
    WITH CHECK (
        user_id = auth.uid()
        AND status = 'pending'
        AND reviewed_by IS NULL
        AND reviewed_at IS NULL
    );

-- 6) Tabla de solicitudes de retiro para conductores
CREATE TABLE IF NOT EXISTS public.withdrawal_requests (
    id               UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    driver_id        UUID          NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    amount           NUMERIC(10,2) NOT NULL CHECK (amount >= 1.00),
    bank             TEXT          NOT NULL,
    account_type     TEXT          NOT NULL CHECK (account_type IN ('ahorros', 'corriente')),
    account_number   TEXT          NOT NULL,
    holder_id_number TEXT          NOT NULL,
    status           TEXT          NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'paid', 'rejected')),
    receipt_url      TEXT,
    reject_reason    TEXT,
    reviewed_by      UUID          REFERENCES public.profiles(id),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    reviewed_at      TIMESTAMPTZ,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_withdrawal_requests_driver
    ON public.withdrawal_requests(driver_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_withdrawal_requests_status
    ON public.withdrawal_requests(status, created_at DESC);

ALTER TABLE public.withdrawal_requests ENABLE ROW LEVEL SECURITY;

DROP TRIGGER IF EXISTS withdrawal_requests_updated_at ON public.withdrawal_requests;
CREATE TRIGGER withdrawal_requests_updated_at
    BEFORE UPDATE ON public.withdrawal_requests
    FOR EACH ROW EXECUTE FUNCTION update_updated_at();

DROP POLICY IF EXISTS "withdrawals: conductor ve las suyas" ON public.withdrawal_requests;
CREATE POLICY "withdrawals: conductor ve las suyas"
    ON public.withdrawal_requests FOR SELECT
    USING (driver_id = auth.uid());

DROP POLICY IF EXISTS "withdrawals: admin ve todas" ON public.withdrawal_requests;
CREATE POLICY "withdrawals: admin ve todas"
    ON public.withdrawal_requests FOR SELECT
    USING (public.user_role() = 'admin');

-- Nota: INSERT y UPDATE sobre withdrawal_requests solo ocurren vía RPCs SECURITY DEFINER.

-- 7) Bucket privado 'receipts' para comprobantes de recarga y pagos de retiro
INSERT INTO storage.buckets (id, name, public)
VALUES ('receipts', 'receipts', false)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "receipts: usuario sube su comprobante" ON storage.objects;
CREATE POLICY "receipts: usuario sube su comprobante"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'receipts'
        AND auth.uid()::text = (storage.foldername(name))[1]
    );

DROP POLICY IF EXISTS "receipts: usuario ve sus comprobantes" ON storage.objects;
CREATE POLICY "receipts: usuario ve sus comprobantes"
    ON storage.objects FOR SELECT
    TO authenticated
    USING (
        bucket_id = 'receipts' AND (
            auth.uid()::text = (storage.foldername(name))[1]
            OR public.user_role() = 'admin'
            OR EXISTS (
                SELECT 1 FROM public.withdrawal_requests wr
                WHERE wr.driver_id = auth.uid()
                  AND wr.receipt_url = name
            )
        )
    );

DROP POLICY IF EXISTS "receipts: admin gestiona comprobantes" ON storage.objects;
CREATE POLICY "receipts: admin gestiona comprobantes"
    ON storage.objects FOR ALL
    TO authenticated
    USING (bucket_id = 'receipts' AND public.user_role() = 'admin')
    WITH CHECK (bucket_id = 'receipts' AND public.user_role() = 'admin');

-- 8) Helper interno para validar rol admin (acepta service_role o usuario admin)
CREATE OR REPLACE FUNCTION public._assert_wallet_admin(p_admin_id UUID DEFAULT NULL)
RETURNS UUID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_jwt_role   TEXT;
    v_caller_id  UUID;
    v_is_admin   BOOLEAN;
BEGIN
    v_jwt_role := COALESCE(
        NULLIF(current_setting('request.jwt.claims', true), '')::json ->> 'role',
        ''
    );

    v_caller_id := COALESCE(auth.uid(), p_admin_id);

    IF v_jwt_role = 'service_role' THEN
        RETURN v_caller_id;
    END IF;

    SELECT role = 'admin' INTO v_is_admin
    FROM public.profiles
    WHERE id = auth.uid();

    IF COALESCE(v_is_admin, FALSE) IS NOT TRUE THEN
        RAISE EXCEPTION 'Solo un administrador puede ejecutar esta operación';
    END IF;

    RETURN auth.uid();
END;
$$;

REVOKE ALL ON FUNCTION public._assert_wallet_admin(UUID) FROM PUBLIC;

-- 9) RPC: approve_recharge(request_id, admin_id)
CREATE OR REPLACE FUNCTION public.approve_recharge(
    p_request_id UUID,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id       UUID;
    v_req            public.top_up_requests%ROWTYPE;
    v_max_recharge   NUMERIC(10,2);
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    SELECT COALESCE(max_recharge, 100.00) INTO v_max_recharge
    FROM public.wallet_settings WHERE id = 1;

    SELECT * INTO v_req
    FROM public.top_up_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de recarga no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Esta solicitud ya fue procesada (estado actual: %)', v_req.status;
    END IF;

    IF v_req.amount <= 0 OR v_req.amount > COALESCE(v_max_recharge, 100.00) THEN
        RAISE EXCEPTION 'Monto fuera de rango permitido ($0.01 - $%)', COALESCE(v_max_recharge, 100.00);
    END IF;

    -- Obtener o crear wallet y bloquear fila
    INSERT INTO public.wallets (profile_id, balance)
    VALUES (v_req.user_id, 0.00)
    ON CONFLICT (profile_id) DO NOTHING;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_req.user_id
    FOR UPDATE;

    v_balance_after := v_balance_before + v_req.amount;

    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'top_up',
        v_req.amount,
        v_balance_before,
        v_balance_after,
        p_request_id,
        'Recarga aprobada (' || v_req.method || COALESCE(' · Ref: ' || v_req.reference, '') || ')'
    );

    UPDATE public.top_up_requests
    SET status = 'approved',
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.user_id,
        'Recarga aprobada',
        'Tu recarga de $' || to_char(v_req.amount, 'FM999990.00') || ' fue aprobada. Nuevo saldo: $' || to_char(v_balance_after, 'FM999990.00'),
        'recharge_approved',
        jsonb_build_object('request_id', p_request_id, 'amount', v_req.amount, 'balance_after', v_balance_after)
    );

    RETURN jsonb_build_object(
        'success', true,
        'user_id', v_req.user_id,
        'amount', v_req.amount,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.approve_recharge(UUID, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.approve_recharge(UUID, UUID) TO authenticated, service_role;

-- Mantener compatibilidad con approve_top_up_request(UUID) existente
CREATE OR REPLACE FUNCTION public.approve_top_up_request(p_request_id UUID)
RETURNS void
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
    PERFORM public.approve_recharge(p_request_id, auth.uid());
END;
$$;

REVOKE EXECUTE ON FUNCTION public.approve_top_up_request(UUID) FROM anon, authenticated;

-- 10) RPC: reject_recharge(request_id, reason, admin_id)
CREATE OR REPLACE FUNCTION public.reject_recharge(
    p_request_id UUID,
    p_reason     TEXT,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id UUID;
    v_req      public.top_up_requests%ROWTYPE;
    v_reason   TEXT;
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);
    v_reason := NULLIF(trim(COALESCE(p_reason, '')), '');

    IF v_reason IS NULL THEN
        RAISE EXCEPTION 'Debes ingresar el motivo del rechazo';
    END IF;

    SELECT * INTO v_req
    FROM public.top_up_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de recarga no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Esta solicitud ya fue procesada (estado actual: %)', v_req.status;
    END IF;

    UPDATE public.top_up_requests
    SET status = 'rejected',
        reject_reason = v_reason,
        admin_notes = v_reason,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.user_id,
        'Recarga rechazada',
        'Tu recarga de $' || to_char(v_req.amount, 'FM999990.00') || ' fue rechazada. Motivo: ' || v_reason,
        'recharge_rejected',
        jsonb_build_object('request_id', p_request_id, 'reason', v_reason)
    );

    RETURN jsonb_build_object('success', true, 'user_id', v_req.user_id, 'amount', v_req.amount);
END;
$$;

REVOKE ALL ON FUNCTION public.reject_recharge(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.reject_recharge(UUID, TEXT, UUID) TO authenticated, service_role;

-- 11) RPC: request_withdrawal(amount, datos bancarios) -> conductor autenticado
CREATE OR REPLACE FUNCTION public.request_withdrawal(
    p_amount           NUMERIC,
    p_bank             TEXT,
    p_account_type     TEXT,
    p_account_number   TEXT,
    p_holder_id_number TEXT
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_uid            UUID := auth.uid();
    v_role           user_role;
    v_min_withdrawal NUMERIC(10,2);
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
    v_pending_count  INTEGER;
    v_withdrawal_id  UUID;
    v_bank           TEXT := trim(COALESCE(p_bank, ''));
    v_acc_type       TEXT := lower(trim(COALESCE(p_account_type, '')));
    v_acc_num        TEXT := trim(COALESCE(p_account_number, ''));
    v_holder_id      TEXT := trim(COALESCE(p_holder_id_number, ''));
BEGIN
    IF v_uid IS NULL THEN
        RAISE EXCEPTION 'Usuario no autenticado';
    END IF;

    SELECT role INTO v_role FROM public.profiles WHERE id = v_uid;
    IF v_role IS DISTINCT FROM 'driver' THEN
        RAISE EXCEPTION 'Solo los conductores pueden solicitar retiros';
    END IF;

    SELECT COALESCE(min_withdrawal, 5.00) INTO v_min_withdrawal
    FROM public.wallet_settings WHERE id = 1;

    IF p_amount IS NULL OR p_amount <= 0 THEN
        RAISE EXCEPTION 'El monto debe ser mayor a $0.00';
    END IF;

    IF p_amount < COALESCE(v_min_withdrawal, 5.00) THEN
        RAISE EXCEPTION 'El monto mínimo de retiro es $%', COALESCE(v_min_withdrawal, 5.00);
    END IF;

    IF length(v_bank) < 2 OR length(v_acc_num) < 5 OR length(v_holder_id) < 8 THEN
        RAISE EXCEPTION 'Completa correctamente todos los datos bancarios';
    END IF;

    IF v_acc_type NOT IN ('ahorros', 'corriente') THEN
        RAISE EXCEPTION 'Tipo de cuenta inválido (debe ser ahorros o corriente)';
    END IF;

    -- Bloquear wallet del conductor para evitar race conditions
    INSERT INTO public.wallets (profile_id, balance)
    VALUES (v_uid, 0.00)
    ON CONFLICT (profile_id) DO NOTHING;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_uid
    FOR UPDATE;

    -- Validar que no tenga otro retiro pendiente
    SELECT COUNT(*) INTO v_pending_count
    FROM public.withdrawal_requests
    WHERE driver_id = v_uid AND status = 'pending';

    IF v_pending_count > 0 THEN
        RAISE EXCEPTION 'Ya tienes un retiro pendiente en revisión';
    END IF;

    IF v_balance_before < p_amount THEN
        RAISE EXCEPTION 'Saldo disponible insuficiente (disponible: $%)', to_char(v_balance_before, 'FM999990.00');
    END IF;

    v_balance_after := v_balance_before - p_amount;

    -- Descontar (bloquear) saldo disponible
    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    -- Crear solicitud de retiro
    INSERT INTO public.withdrawal_requests (
        driver_id, amount, bank, account_type, account_number, holder_id_number, status
    ) VALUES (
        v_uid, p_amount, v_bank, v_acc_type, v_acc_num, v_holder_id, 'pending'
    )
    RETURNING id INTO v_withdrawal_id;

    -- Registrar movimiento
    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'withdrawal',
        p_amount,
        v_balance_before,
        v_balance_after,
        v_withdrawal_id,
        'Retiro solicitado (' || v_bank || ' · ' || v_acc_num || ')'
    );

    -- Guardar datos bancarios en el perfil para el próximo retiro
    UPDATE public.profiles
    SET bank_name = v_bank,
        bank_account_type = v_acc_type,
        bank_account_number = v_acc_num,
        bank_holder_id = v_holder_id,
        updated_at = NOW()
    WHERE id = v_uid;

    RETURN jsonb_build_object(
        'success', true,
        'id', v_withdrawal_id,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.request_withdrawal(NUMERIC, TEXT, TEXT, TEXT, TEXT) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.request_withdrawal(NUMERIC, TEXT, TEXT, TEXT, TEXT) TO authenticated;

-- 12) RPC: mark_withdrawal_paid(request_id, receipt_url, admin_id)
CREATE OR REPLACE FUNCTION public.mark_withdrawal_paid(
    p_request_id  UUID,
    p_receipt_url TEXT,
    p_admin_id    UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id UUID;
    v_req      public.withdrawal_requests%ROWTYPE;
    v_receipt  TEXT := NULLIF(trim(COALESCE(p_receipt_url, '')), '');
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    IF v_receipt IS NULL THEN
        RAISE EXCEPTION 'Debes subir el comprobante de transferencia';
    END IF;

    SELECT * INTO v_req
    FROM public.withdrawal_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de retiro no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Este retiro ya fue procesado (estado actual: %)', v_req.status;
    END IF;

    UPDATE public.withdrawal_requests
    SET status = 'paid',
        receipt_url = v_receipt,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.driver_id,
        'Retiro pagado',
        'Tu retiro de $' || to_char(v_req.amount, 'FM999990.00') || ' a ' || v_req.bank || ' fue transferido.',
        'withdrawal_paid',
        jsonb_build_object('request_id', p_request_id, 'amount', v_req.amount)
    );

    RETURN jsonb_build_object('success', true, 'driver_id', v_req.driver_id, 'amount', v_req.amount);
END;
$$;

REVOKE ALL ON FUNCTION public.mark_withdrawal_paid(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.mark_withdrawal_paid(UUID, TEXT, UUID) TO authenticated, service_role;

-- 13) RPC: reject_withdrawal(request_id, reason, admin_id) -> devuelve saldo con movimiento 'withdrawal_reversal'
CREATE OR REPLACE FUNCTION public.reject_withdrawal(
    p_request_id UUID,
    p_reason     TEXT,
    p_admin_id   UUID DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
    v_admin_id       UUID;
    v_req            public.withdrawal_requests%ROWTYPE;
    v_reason         TEXT := NULLIF(trim(COALESCE(p_reason, '')), '');
    v_wallet_id      UUID;
    v_balance_before NUMERIC(12,2);
    v_balance_after  NUMERIC(12,2);
BEGIN
    v_admin_id := public._assert_wallet_admin(p_admin_id);

    IF v_reason IS NULL THEN
        RAISE EXCEPTION 'Debes ingresar el motivo del rechazo';
    END IF;

    SELECT * INTO v_req
    FROM public.withdrawal_requests
    WHERE id = p_request_id
    FOR UPDATE;

    IF v_req.id IS NULL THEN
        RAISE EXCEPTION 'Solicitud de retiro no encontrada';
    END IF;

    IF v_req.status <> 'pending' THEN
        RAISE EXCEPTION 'Este retiro ya fue procesado (estado actual: %)', v_req.status;
    END IF;

    SELECT id, balance INTO v_wallet_id, v_balance_before
    FROM public.wallets
    WHERE profile_id = v_req.driver_id
    FOR UPDATE;

    IF v_wallet_id IS NULL THEN
        RAISE EXCEPTION 'Billetera no encontrada para el conductor %', v_req.driver_id;
    END IF;

    v_balance_after := v_balance_before + v_req.amount;

    UPDATE public.wallets
    SET balance = v_balance_after,
        updated_at = NOW()
    WHERE id = v_wallet_id;

    INSERT INTO public.wallet_transactions (
        wallet_id, type, amount, balance_before, balance_after, ref_id, description
    ) VALUES (
        v_wallet_id,
        'withdrawal_reversal',
        v_req.amount,
        v_balance_before,
        v_balance_after,
        p_request_id,
        'Reverso de retiro rechazado: ' || v_reason
    );

    UPDATE public.withdrawal_requests
    SET status = 'rejected',
        reject_reason = v_reason,
        reviewed_by = v_admin_id,
        reviewed_at = NOW(),
        updated_at = NOW()
    WHERE id = p_request_id;

    INSERT INTO public.notifications (user_id, title, body, type, data)
    VALUES (
        v_req.driver_id,
        'Retiro rechazado',
        'Tu retiro de $' || to_char(v_req.amount, 'FM999990.00') || ' fue rechazado y devuelto a tu saldo. Motivo: ' || v_reason,
        'withdrawal_rejected',
        jsonb_build_object('request_id', p_request_id, 'reason', v_reason, 'balance_after', v_balance_after)
    );

    RETURN jsonb_build_object(
        'success', true,
        'driver_id', v_req.driver_id,
        'amount', v_req.amount,
        'balance_after', v_balance_after
    );
END;
$$;

REVOKE ALL ON FUNCTION public.reject_withdrawal(UUID, TEXT, UUID) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION public.reject_withdrawal(UUID, TEXT, UUID) TO authenticated, service_role;
