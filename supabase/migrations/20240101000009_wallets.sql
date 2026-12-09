-- Tablas: wallets y wallet_transactions

-- ══════════════════════════════════════════════════
-- wallets
-- ══════════════════════════════════════════════════
CREATE TABLE public.wallets (
    id              UUID         PRIMARY KEY DEFAULT uuid_generate_v4(),
    profile_id      UUID         NOT NULL UNIQUE REFERENCES public.profiles(id) ON DELETE CASCADE,
    balance         NUMERIC(12,2) NOT NULL DEFAULT 0.00 CHECK (balance >= 0),
    lifetime_earned NUMERIC(12,2) NOT NULL DEFAULT 0.00,  -- Solo conductores: ganancias acumuladas
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallets_profile ON public.wallets(profile_id);

ALTER TABLE public.wallets ENABLE ROW LEVEL SECURITY;

-- ══════════════════════════════════════════════════
-- wallet_transactions
-- ══════════════════════════════════════════════════
CREATE TABLE public.wallet_transactions (
    id             UUID             PRIMARY KEY DEFAULT uuid_generate_v4(),
    wallet_id      UUID             NOT NULL REFERENCES public.wallets(id),
    trip_id        UUID             REFERENCES public.trips(id),
    type           transaction_type NOT NULL,
    amount         NUMERIC(10,2)    NOT NULL,         -- Siempre positivo
    balance_before NUMERIC(12,2)    NOT NULL,
    balance_after  NUMERIC(12,2)    NOT NULL,
    description    TEXT,
    created_at     TIMESTAMPTZ      NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_wallet_tx_wallet ON public.wallet_transactions(wallet_id);
CREATE INDEX idx_wallet_tx_trip   ON public.wallet_transactions(trip_id);
CREATE INDEX idx_wallet_tx_date   ON public.wallet_transactions(created_at DESC);

ALTER TABLE public.wallet_transactions ENABLE ROW LEVEL SECURITY;
