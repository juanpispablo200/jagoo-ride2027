-- Tabla: reports

CREATE TABLE public.reports (
    id           UUID          PRIMARY KEY DEFAULT uuid_generate_v4(),
    reporter_id  UUID          NOT NULL REFERENCES public.profiles(id),
    reported_id  UUID          REFERENCES public.profiles(id),
    trip_id      UUID          REFERENCES public.trips(id),
    type         report_type   NOT NULL DEFAULT 'other',
    description  TEXT          NOT NULL,
    status       report_status NOT NULL DEFAULT 'open',
    admin_notes  TEXT,
    resolved_by  UUID          REFERENCES public.profiles(id),
    resolved_at  TIMESTAMPTZ,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_reports_status   ON public.reports(status);
CREATE INDEX idx_reports_reporter ON public.reports(reporter_id);
CREATE INDEX idx_reports_reported ON public.reports(reported_id);

ALTER TABLE public.reports ENABLE ROW LEVEL SECURITY;
