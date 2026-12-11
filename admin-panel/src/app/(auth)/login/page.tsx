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
          <img
            src="/jagoo-logo.png"
            alt="Jagoo Ride"
            className="h-24 w-24 rounded-2xl shadow-md"
          />
          <h1 className="mt-4 text-2xl font-bold tracking-tight text-[#111C18]">
            Jagoo Ride
          </h1>
          <p className="mt-1 text-sm text-[#64746C]">Panel de Administración</p>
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
