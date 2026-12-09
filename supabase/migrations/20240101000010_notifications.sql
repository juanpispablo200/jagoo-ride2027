-- Tabla: notifications

CREATE TABLE public.notifications (
    id       UUID        PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id  UUID        NOT NULL REFERENCES public.profiles(id) ON DELETE CASCADE,
    title    TEXT        NOT NULL,
    body     TEXT        NOT NULL,
    data     JSONB,                      -- Payload adicional (trip_id, etc.)
    type     TEXT        NOT NULL,       -- 'trip_request', 'trip_accepted', etc.
    is_read  BOOLEAN     NOT NULL DEFAULT FALSE,
    sent_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    read_at  TIMESTAMPTZ
);

CREATE INDEX idx_notifications_user   ON public.notifications(user_id);
CREATE INDEX idx_notifications_unread ON public.notifications(user_id, is_read) WHERE is_read = FALSE;

ALTER TABLE public.notifications ENABLE ROW LEVEL SECURITY;
