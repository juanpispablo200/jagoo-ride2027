import LoginForm from './_components/LoginForm'

interface LoginPageProps {
  searchParams: { error?: string }
}

export default function LoginPage({ searchParams }: LoginPageProps) {
  const noAdminError = searchParams.error === 'no_admin'

  return (
    <div className="min-h-screen flex items-center justify-center bg-background">
      <div className="w-full max-w-md px-4">
        <div className="mb-8 flex flex-col items-center text-center">
          <div className="flex h-24 w-24 items-center justify-center rounded-2xl bg-[#181B2A] p-2.5 shadow-md ring-2 ring-[#FFD000]/50">
            <img
              src="/tena-escudo.png"
              alt="GAD Municipal de Tena"
              className="h-full w-full object-contain"
            />
          </div>
          <h1 className="mt-4 text-2xl font-bold tracking-tight text-[#1C1B1F]">
            Jagoo Ride · Tena
          </h1>
          <p className="mt-1 text-sm text-[#7A7A7A]">
            GAD Municipal de Tena · Alcaldía de la DIGNIDAD
          </p>
        </div>

        {noAdminError && (
          <div className="mb-4 rounded-md bg-red-50 border border-red-200 p-3 text-sm text-red-700">
            No tienes permisos de administrador para acceder al panel.
          </div>
        )}

        <LoginForm />
      </div>
    </div>
  )
}
