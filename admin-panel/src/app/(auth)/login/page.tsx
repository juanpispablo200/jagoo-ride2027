import LoginForm from './_components/LoginForm'

interface LoginPageProps {
  searchParams: { error?: string }
}

export default function LoginPage({ searchParams }: LoginPageProps) {
  const noAdminError = searchParams.error === 'no_admin'

  return (
    <div className="min-h-screen flex items-center justify-center bg-background">
      <div className="w-full max-w-md px-4">
        <div className="mb-8 text-center">
          <h1 className="text-3xl font-bold text-primary">RideApp</h1>
          <p className="mt-2 text-muted-foreground">Panel de Administración</p>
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
