# Reporte Paso 3 — Panel Admin Next.js

## Archivos creados

```
admin-panel/
├── .env.example
├── components.json
├── next.config.js
├── package.json
├── postcss.config.js
├── tailwind.config.ts
├── tsconfig.json
└── src/
    ├── middleware.ts
    ├── actions/
    │   ├── drivers.ts
    │   └── fare-config.ts
    ├── app/
    │   ├── globals.css
    │   ├── layout.tsx
    │   ├── page.tsx
    │   ├── (admin)/
    │   │   ├── layout.tsx
    │   │   ├── dashboard/
    │   │   │   └── page.tsx
    │   │   ├── drivers/
    │   │   │   ├── page.tsx
    │   │   │   └── [id]/
    │   │   │       └── page.tsx
    │   │   ├── fare-config/
    │   │   │   └── page.tsx
    │   │   ├── reports/
    │   │   │   └── page.tsx
    │   │   ├── trips/
    │   │   │   └── page.tsx
    │   │   └── users/
    │   │       └── page.tsx
    │   └── (auth)/
    │       └── login/
    │           ├── page.tsx
    │           └── _components/
    │               └── LoginForm.tsx
    ├── components/
    │   ├── dashboard/
    │   │   └── StatsCards.tsx
    │   ├── drivers/
    │   │   ├── ApproveBlockDialog.tsx
    │   │   ├── DocumentViewer.tsx
    │   │   ├── DriverDetail.tsx
    │   │   └── DriversList.tsx
    │   ├── fare-config/
    │   │   └── FareConfigForm.tsx
    │   ├── layout/
    │   │   ├── Header.tsx
    │   │   └── Sidebar.tsx
    │   └── ui/
    │       ├── badge.tsx
    │       ├── button.tsx
    │       ├── card.tsx
    │       ├── dialog.tsx
    │       ├── input.tsx
    │       ├── label.tsx
    │       ├── select.tsx
    │       ├── separator.tsx
    │       ├── skeleton.tsx
    │       ├── table.tsx
    │       └── textarea.tsx
    ├── hooks/
    │   ├── useDriverDetail.ts
    │   └── useDrivers.ts
    ├── lib/
    │   ├── utils.ts
    │   └── supabase/
    │       ├── admin.ts
    │       ├── client.ts
    │       └── server.ts
    └── types/
        └── database.types.ts
```

## Cómo instalar y ejecutar

```bash
cd admin-panel
npm install
cp .env.example .env.local
# Editar .env.local con credenciales reales
npm run dev
# Abrir http://localhost:3000
```

## Flujos que se pueden probar con un usuario admin real

1. **Login de admin** — ir a `/login`, ingresar email y contraseña del usuario admin creado por el seed. El middleware verifica `role = 'admin'` y redirige al dashboard; cualquier otro rol queda en `/login`.
2. **Dashboard con métricas** — ver en `/dashboard` las tarjetas de conductores pendientes, aprobados y bloqueados, con conteos en tiempo real desde Supabase.
3. **Lista de conductores con filtros** — en `/drivers` filtrar por estado (Todos / Pendientes / Aprobados / Bloqueados) y navegar al detalle de cada conductor.
4. **Ver documentos de un conductor** — en `/drivers/[id]` abrir cédula, licencia y foto del vehículo desde el bucket privado de Storage mediante URLs firmadas (signed URLs) generadas por la Server Action `getSignedDocumentUrl`.
5. **Aprobar un conductor** — en la página de detalle, clic en "Aprobar conductor"; el diálogo de confirmación llama a la Server Action `approveDriver`, que actualiza `status = 'approved'` en la base de datos.
6. **Bloquear un conductor** — en la página de detalle, clic en "Bloquear conductor"; el diálogo exige una razón escrita antes de habilitar la confirmación. La Server Action `blockDriver` guarda el motivo en `rejection_reason`.
7. **Configurar tarifas** — en `/fare-config` editar los cuatro campos (tarifa base, por km, por minuto y mínima) para Taxi y Moto; el formulario valida que todos sean números positivos antes de llamar a `updateFareConfig`.
8. **Ver estructura de viajes, usuarios y reportes** — las páginas `/trips`, `/users` y `/reports` muestran tablas con columnas definidas; en esta fase no cargan datos reales, pero la estructura está lista para conectar.

## Qué queda para la Fase D

1. **Viajes activos e históricos** — conectar `/trips` a la tabla `trips` con filtros por estado, fecha y tipo de servicio, y mostrar mapa en tiempo real de los viajes activos.
2. **Gestión de usuarios** — conectar `/users` a `profiles` para listar pasajeros y conductores, ver su historial y activar/desactivar cuentas.
3. **Gestión de reportes** — conectar `/reports` a la tabla `reports`, permitir cambiar estado (`open → in_review → resolved / dismissed`) y agregar notas de revisión.
4. **Validación server-side de nota al bloquear** — la Server Action `blockDriver` recibe `note` como parámetro opcional; convendría validar server-side que sea no vacío para prevenir bloqueos sin razón desde llamadas directas a la API.
5. **Completar tipos en `database.types.ts`** — agregar `updated_at` y `fcm_token` a `Profile`, y cambiar `Report.type` y `Report.status` a union types literales en lugar de `string`.
6. **Métricas de ganancias y estadísticas** — tarjetas con ingresos del día, semana y mes; conductores en línea en tiempo real; viajes por tipo de servicio.
7. **Exportación de datos** — descarga CSV/Excel del historial de viajes y conductores para reportes operativos.

## Decisiones que requieren confirmación antes de la Fase B

1. **Validación server-side de nota al bloquear** — la revisión identificó que `blockDriver` acepta `note` como parámetro opcional sin validarlo en el servidor. Una llamada directa a la API (bypaseando el UI) podría bloquear a un conductor sin registrar razón. ¿Se agrega la validación server-side ahora, o se deja como mejora en la Fase D?
2. **`getSession()` vs `getUser()` en la página raíz** — `src/app/page.tsx` usa `supabase.auth.getSession()` para decidir a qué ruta redirigir. Esto no expone datos ni bypasea autenticación (la protección real está en el middleware y el layout), pero `getUser()` sería más estricto. ¿Se corrige en este paso o se acepta como está?
3. **Acceso a documentos privados** — los signed URLs tienen una duración predeterminada (definida en `getSignedDocumentUrl`). ¿Cuánto tiempo deben durar? ¿1 hora, 15 minutos? Esto afecta la experiencia si el admin deja la página abierta.
4. **Permisos para configurar tarifas** — actualmente solo `role = 'admin'` puede cambiar tarifas. ¿Habrá un rol de operador con acceso limitado (solo tarifas, sin gestión de conductores o usuarios) en fases futuras?
