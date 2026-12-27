import LoginForm from './_components/LoginForm'

interface LoginPageProps {
  searchParams: { error?: string }
}

export default function LoginPage({ searchParams }: LoginPageProps) {
  const noAdminError = searchParams.error === 'no_admin'

  return (
    <div className="min-h-screen flex items-center justify-center bg-gradient-to-br from-[#F8FAFC] via-white to-[#EEF7F2] px-4 py-12">
      <div className="w-full max-w-[420px]">
        <div className="mb-7 flex flex-col items-center text-center">
          <div className="flex items-center gap-3">
            <div className="flex h-20 w-20 items-center justify-center rounded-2xl border border-slate-200/90 bg-white p-2 shadow-[0_8px_24px_rgba(11,93,46,0.08)]">
              <img
                src="/tena-se-mueve-mark.png"
                alt="Logo Tena Se Mueve"
                className="h-full w-full object-contain"
              />
            </div>
            <div className="flex h-14 w-14 items-center justify-center rounded-xl border border-emerald-200/80 bg-white p-2 shadow-xs">
              <img
                src="/tena-escudo.png"
                alt="GAD Municipal de Tena"
                className="h-full w-full object-contain"
              />
            </div>
          </div>
          <span className="mt-4 inline-flex items-center rounded-full bg-emerald-50 px-3 py-1 text-[11px] font-bold uppercase tracking-wider text-[#0B5D2E] ring-1 ring-emerald-200/80">
            GAD Municipal de Tena
          </span>
          <h1 className="mt-3 text-2xl font-bold tracking-tight text-slate-900">
            Consola Tena Se Mueve
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Acceso institucional por rol · Movilidad segura
          </p>
        </div>

        {noAdminError && (
          <div className="mb-4 rounded-xl border border-red-200 bg-red-50 px-4 py-3 text-sm font-medium text-red-700">
            No tienes permisos de administrador activos para acceder al panel.
          </div>
        )}

        <LoginForm />

        <p className="mt-6 text-center text-xs text-slate-400">
          Alcaldía de la Dignidad · Tena, Napo · Ecuador
        </p>
      </div>
    </div>
  )
}
