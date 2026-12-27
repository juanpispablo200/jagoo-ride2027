'use client'

import { useState } from 'react'
import { createClient } from '@/lib/supabase/client'
import { getRoleHomePath, type AdminSubrole } from '@/lib/admin-roles'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

export default function LoginForm() {
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [loading, setLoading] = useState(false)

  function validateEmail(value: string): boolean {
    return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value)
  }

  async function handleSubmit(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault()
    setError(null)

    if (!validateEmail(email)) {
      setError('Ingresa un correo electrónico válido.')
      return
    }
    if (!password) {
      setError('La contraseña no puede estar vacía.')
      return
    }

    setLoading(true)
    const supabase = createClient()

    const { error: signInError } = await supabase.auth.signInWithPassword({
      email,
      password,
    })

    if (signInError) {
      setLoading(false)
      if (signInError.message.includes('Invalid login credentials')) {
        setError('Correo o contraseña incorrectos.')
      } else if (signInError.message.includes('Email not confirmed')) {
        setError('El correo electrónico no ha sido confirmado.')
      } else {
        setError('Error al iniciar sesión. Inténtalo de nuevo.')
      }
      return
    }

    const { data: { user } } = await supabase.auth.getUser()
    if (!user) {
      setLoading(false)
      setError('No se pudo obtener la información del usuario.')
      return
    }

    const { data: profile, error: profileError } = await supabase
      .from('profiles')
      .select('role, is_active, admin_role')
      .eq('id', user.id)
      .single()

    if (profileError) {
      await supabase.auth.signOut()
      setLoading(false)
      setError(`Error leyendo perfil: ${profileError.message}`)
      return
    }

    if (profile?.role !== 'admin' || profile?.is_active === false) {
      await supabase.auth.signOut()
      setLoading(false)
      setError('No tienes permisos de administrador activos.')
      return
    }

    const adminRole: AdminSubrole =
      (profile?.admin_role as AdminSubrole | null) ?? 'super_admin'
    window.location.href = getRoleHomePath(adminRole)
  }

  return (
    <Card className="rounded-2xl border-slate-200/90 bg-white shadow-[0_8px_30px_rgba(15,23,42,0.06)]">
      <CardHeader className="pb-4">
        <CardTitle className="text-lg font-bold text-slate-900">
          Iniciar sesión
        </CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={handleSubmit} className="space-y-4" noValidate>
          <div className="space-y-1.5">
            <Label htmlFor="email" className="text-xs font-semibold text-slate-700">
              Correo institucional
            </Label>
            <Input
              id="email"
              type="email"
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="admin@jagootena.ec"
              required
              autoComplete="email"
              className="h-11 rounded-xl border-slate-200 bg-slate-50/70 focus:border-[#0B5D2E] focus:bg-white"
            />
          </div>

          <div className="space-y-1.5">
            <Label htmlFor="password" className="text-xs font-semibold text-slate-700">
              Contraseña
            </Label>
            <Input
              id="password"
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
              placeholder="••••••••"
              required
              autoComplete="current-password"
              className="h-11 rounded-xl border-slate-200 bg-slate-50/70 focus:border-[#0B5D2E] focus:bg-white"
            />
          </div>

          {error && (
            <div className="rounded-xl border border-red-200 bg-red-50 px-3.5 py-2.5 text-sm text-red-700">
              {error}
            </div>
          )}

          <Button
            type="submit"
            className="h-11 w-full rounded-xl bg-[#0B5D2E] text-sm font-semibold text-white hover:bg-[#084924]"
            disabled={loading}
          >
            {loading ? 'Ingresando...' : 'Entrar al panel'}
          </Button>
        </form>
      </CardContent>
    </Card>
  )
}
