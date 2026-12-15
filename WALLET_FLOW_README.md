# Jagoo Ride — Sistema de Billetera, Recargas y Retiros

Guía rápida de configuración y pruebas del flujo completo de **Billetera** (Pasajero, Conductor, Admin Panel y Supabase).

---

## 1. Requisitos previos en Supabase

1. Abre el **SQL Editor** de tu proyecto Supabase (`https://vrrimvhrootefjkenuzv.supabase.co`).
2. Ejecuta el contenido completo de la migración:
   `supabase/migrations/20240101000027_wallet_recharges_withdrawals.sql`
3. Verifica que se hayan creado/actualizado:
   - Tablas: `wallet_settings`, `withdrawal_requests`, columnas extendidas en `top_up_requests`, `wallet_transactions`, `wallets`, `profiles`.
   - Bucket privado de Storage: `receipts` (`public = false`) con políticas RLS para usuarios y admin.
   - Funciones RPC atómicas: `approve_recharge`, `reject_recharge`, `request_withdrawal`, `mark_withdrawal_paid`, `reject_withdrawal`.
4. Entra al **Panel Admin Web** → **Ajustes** (`/dashboard/settings`) y configura al menos una cuenta bancaria real de Jagoo Ride, el mínimo de retiro (ej. `$5.00`) y el máximo de recarga (ej. `$100.00`).

---

## 2. Flujo 1: Recarga del Pasajero → Aprobación del Admin → Saldo Actualizado

1. **App Pasajero (`app-passenger`)**:
   - Abre la pestaña o pantalla **Billetera**.
   - Verifica el saldo inicial (por defecto `$0.00`) y pulsa **Recargar**.
   - Selecciona un monto (`$5`, `$10`, `$20` u `Otro` hasta el máximo configurado).
   - Selecciona método (`Transferencia` o `Depósito`).
   - Copia los datos bancarios de Jagoo Ride mostrados dinámicamente desde `wallet_settings`.
   - Ingresa el número de referencia/comprobante, adjunta la imagen del comprobante desde la galería y envía la solicitud.
   - El comprobante se sube al bucket privado `receipts` y la solicitud queda en estado **Pendiente** dentro de la pestaña **Solicitudes**.
2. **Panel Admin Web (`admin-panel`)**:
   - En el menú lateral verás el contador de solicitudes pendientes en **Recargas de Saldo** (`/dashboard/top-ups`).
   - Haz clic en **Ver comprobante** para abrir el modal con zoom (URL firmada temporal desde el bucket privado).
   - Haz clic en **Aprobar** y confirma en el diálogo.
   - El servidor ejecuta `approve_recharge`, valida que siga `pending` (idempotente), suma el monto a `wallets`, inserta el registro con `balance_after` en `wallet_transactions`, guarda `reviewed_by` / `reviewed_at` y crea la notificación.
   - *(Prueba alternativa de rechazo)*: Si haces clic en **Rechazar**, debes ingresar un motivo obligatorio; el pasajero verá la solicitud **Rechazada** con el motivo y un banner de notificación.
3. **Verificación**:
   - En **App Pasajero → Billetera**, al recargar o abrir la pantalla aparece el banner de notificación *"Recarga aprobada"*, el saldo refleja el incremento y en **Movimientos** aparece la recarga con su `balance_after`.
   - En **Panel Admin → Usuarios**, haz clic en **Billetera** junto al pasajero para auditar su saldo e historial completo.

---

## 3. Flujo 2: Retiro del Conductor → Pago del Admin → Estado Actualizado

1. **App Conductor (`app-driver`)**:
   - Asegúrate de que el conductor tenga saldo disponible >= mínimo de retiro (ej. `$5.00`) proveniente de viajes o recargas/ajustes.
   - Abre **Ganancias → Retirar**.
   - **Paso 1 (Monto)**: ingresa un monto válido (`>= mínimo de retiro` y `<= saldo disponible`). No se permite iniciar un segundo retiro si ya existe uno **Pendiente**.
   - **Paso 2 (Datos bancarios)**: ingresa banco, tipo de cuenta (`Ahorros` / `Corriente`), número de cuenta y cédula/RUC. Al confirmar se guardan automáticamente en `profiles` para reutilizarlos en futuros retiros.
   - **Paso 3 (Confirmación)**: confirma el retiro. Se ejecuta `request_withdrawal`: descuenta/bloquea el monto inmediatamente del saldo disponible, registra el movimiento `withdrawal` en `wallet_transactions` con `balance_after` y crea la solicitud **Pendiente**.
   - En **Ganancias**, aparece la tarjeta amarilla de **Saldo en retiro pendiente**.
2. **Panel Admin Web (`admin-panel`)**:
   - En el menú lateral abre **Retiros** (`/dashboard/withdrawals`) con su badge de pendientes.
   - Usa el botón **Copiar** para copiar rápidamente los datos bancarios del conductor al realizar la transferencia.
   - Haz clic en **Marcar pagado**, sube la foto/PDF del comprobante de transferencia (se guarda en `receipts`) y confirma.
   - El backend ejecuta `mark_withdrawal_paid`, cambia el estado a `paid`, guarda `receipt_url`, `reviewed_by`, `reviewed_at` y envía la notificación.
   - *(Prueba alternativa de rechazo)*: Si haces clic en **Rechazar** con motivo, `reject_withdrawal` devuelve automáticamente el monto al saldo del conductor registrando un movimiento `withdrawal_reversal` (reverso) con `balance_after`.
3. **Verificación**:
   - En **App Conductor → Ganancias**, desaparece el retiro pendiente, aparece la notificación de **Retiro pagado**, el estado cambia a **Pagado** y el conductor puede pulsar **Ver comprobante** para visualizar la imagen firmada de su transferencia.
   - En **Panel Admin → Reportes**, selecciona el periodo (`Hoy`, `Últimos 7 días`, `Últimos 30 días`, `Todo`) y verifica actualizados **Total Recargado**, **Total Retirado** y **Saldo en Billeteras**.
