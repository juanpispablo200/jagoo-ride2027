'use client'

import { useState } from 'react'
import Link from 'next/link'
import { Download } from 'lucide-react'

const PASSENGER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-passenger.apk'
const DRIVER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-driver.apk'

const TENA_ROUTES = [
  {
    id: '0',
    label: 'Parque Central de Tena → Malecón Escénico',
    fare: '$1.75',
    meta: '1.8 km · ~5 min · Taxi Oficial (4 pasajeros)',
  },
  {
    id: '1',
    label: 'Centro de Tena → Terminal Terrestre',
    fare: '$2.40',
    meta: '3.2 km · ~8 min · Taxi Oficial (4 pasajeros)',
  },
  {
    id: '2',
    label: 'Barrio Aeropuerto → Hospital José María Velasco Ibarra',
    fare: '$2.10',
    meta: '2.6 km · ~7 min · Taxi Oficial (4 pasajeros)',
  },
  {
    id: '3',
    label: 'Parque Lineal → Universidad Regional Amazónica Ikiam',
    fare: '$4.50',
    meta: '7.4 km · ~14 min · Taxi Oficial (4 pasajeros)',
  },
]

const PHONE_MODES = {
  passenger: {
    features: [
      {
        idx: '01',
        title: 'Tarifa oficial antes de viajar',
        desc: 'Conoce el costo estimado de tu carrera en Tena antes de confirmar el taxi, sin cobros sorpresa.',
      },
      {
        idx: '02',
        title: 'Código PIN de 4 dígitos',
        desc: 'Tu carrera solo arranca cuando el conductor digita tu PIN único. Máxima seguridad para familias y turistas.',
      },
      {
        idx: '03',
        title: 'Efectivo o Billetera recargable',
        desc: 'Recarga con transferencia bancaria validada por Tesorería y conserva el historial completo de tus viajes.',
      },
    ],
  },
  driver: {
    features: [
      {
        idx: '01',
        title: 'GPS en segundo plano optimizado',
        desc: 'Mantén tu unidad visible en el mapa municipal y recibe solicitudes cercanas sin consumir datos en exceso.',
      },
      {
        idx: '02',
        title: 'Ganancias claras y retiros al banco',
        desc: 'Consulta tus ingresos del día con cifras tabulares y solicita retiros desde $5.00 con comprobante de Tesorería.',
      },
      {
        idx: '03',
        title: 'Cero distracciones al conducir',
        desc: 'Botones amplios de 52dp, alto contraste para sol directo y avisos institucionales solo cuando estás desconectado.',
      },
    ],
  },
}

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [routeIndex, setRouteIndex] = useState<number>(0)
  const [phoneMode, setPhoneMode] = useState<'passenger' | 'driver'>('passenger')

  const activeRoute = TENA_ROUTES[routeIndex] ?? TENA_ROUTES[0]

  return (
    <div className="min-h-screen bg-white text-[#0F131A] selection:bg-[#FFD000] selection:text-[#141824]">
      {/* Franja Cívica Superior */}
      <div className="border-b border-emerald-200/70 bg-[#F2F8F5] text-[11px] font-semibold tracking-wider text-[#0B5D2E]">
        <div className="mx-auto flex h-9 max-w-[1200px] items-center justify-between px-6">
          <div className="flex items-center gap-2">
            <span className="inline-block h-1.5 w-1.5 rounded-full bg-emerald-600" />
            <span>SISTEMA DE MOVILIDAD URBANA · CANTÓN TENA, NAPO</span>
          </div>
          <span className="hidden sm:inline text-emerald-800/80">
            EXCLUSIVO TAXIS OFICIALES AUTORIZADOS
          </span>
        </div>
      </div>

      {/* Navegación Minimalista */}
      <header className="sticky top-0 z-50 border-b border-[#E6E7EB] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-[76px] max-w-[1200px] items-center justify-between gap-6 px-6">
          <a href="#inicio" className="flex items-center gap-3.5">
            <img
              src="/tena-escudo.png"
              alt="Escudo del Cantón Tena"
              className="h-10 w-10 object-contain"
            />
            <div className="h-7 w-px bg-[#E6E7EB]" />
            <div className="leading-tight">
              <span className="block text-[15px] font-extrabold tracking-tight text-[#0F131A]">
                Jagoo Ride · Tena
              </span>
              <span className="block text-[11px] font-semibold text-[#6E7685]">
                GAD Municipal de Tena
              </span>
            </div>
          </a>

          <nav className="hidden items-center gap-8 text-[13.5px] font-semibold text-[#3A4250] md:flex">
            <a href="#plataforma" className="transition hover:text-[#0F131A]">
              Plataforma
            </a>
            <a href="#seguridad" className="transition hover:text-[#0F131A]">
              Seguridad
            </a>
            <a href="#conductores" className="transition hover:text-[#0F131A]">
              Cooperativas
            </a>
            <a href="#descargas" className="transition hover:text-[#0F131A]">
              Descargas
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href="#descargas"
              className="hidden rounded-[10px] border border-[#E6E7EB] px-4 py-2.5 text-[13px] font-bold text-[#0F131A] transition hover:border-[#0F131A] hover:bg-[#F7F7F5] sm:inline-flex"
            >
              Descargar Apps
            </a>
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex rounded-[10px] bg-[#0B5D2E] px-4 py-2.5 text-[13px] font-bold text-white transition hover:bg-[#084924]"
            >
              {isAdmin ? 'Ir al Panel' : 'Consola GAD'}
            </Link>
          </div>
        </div>
      </header>

      {/* Hero Editorial Asimétrico */}
      <section id="inicio" className="border-b border-[#E6E7EB] py-14 lg:py-20">
        <div className="mx-auto grid max-w-[1200px] items-center gap-12 px-6 lg:grid-cols-12">
          <div className="lg:col-span-6">
            <div className="mb-4 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#018A26]">
              <span className="inline-block h-0.5 w-5 bg-[#018A26]" />
              Movilidad Pública Inteligente
            </div>

            <h1 className="text-4xl font-extrabold leading-[1.04] tracking-[-0.035em] text-[#0F131A] sm:text-[52px]">
              El taxi oficial de Tena, ahora con trazabilidad y tarifa justa.
            </h1>

            <p className="mt-5 max-w-[500px] text-[16px] leading-relaxed text-[#3A4250]">
              Conectamos a ciudadanos y visitantes con unidades de taxi
              habilitadas en el cantón Tena. Verificación documental, código PIN
              al abordar y supervisión en vivo desde la Consola Municipal.
            </p>

            {/* Selector de Ruta Minimalista */}
            <div className="mt-8 max-w-[520px] rounded-[14px] border border-[#E6E7EB] bg-[#F7F7F5] p-4">
              <div className="mb-2.5 flex items-center justify-between text-[11px] font-bold uppercase tracking-[0.08em] text-[#6E7685]">
                <span>Estimador de ruta · Tena</span>
                <span className="text-[#018A26]">Tarifa oficial Taxi</span>
              </div>
              <select
                value={routeIndex}
                onChange={(e) => setRouteIndex(Number(e.target.value))}
                aria-label="Seleccionar ruta en Tena"
                className="w-full rounded-[10px] border border-[#E6E7EB] bg-white px-3.5 py-3 text-sm font-semibold text-[#0F131A] focus:border-[#141824] focus:outline-none"
              >
                {TENA_ROUTES.map((r, i) => (
                  <option key={r.id} value={i}>
                    {r.label}
                  </option>
                ))}
              </select>
              <div className="mt-3.5 flex items-center justify-between gap-3 border-t border-[#E6E7EB] pt-3.5">
                <div>
                  <div className="text-[28px] font-extrabold leading-none tracking-tight tabular-nums text-[#0F131A]">
                    {activeRoute.fare}
                  </div>
                  <div className="mt-1 text-xs text-[#6E7685] tabular-nums">
                    {activeRoute.meta}
                  </div>
                </div>
                <a
                  href={PASSENGER_APK_URL}
                  className="inline-flex rounded-[10px] bg-[#0B5D2E] px-4 py-2.5 text-[13px] font-bold text-white transition hover:bg-[#084924]"
                >
                  Pedir en la App
                </a>
              </div>
            </div>

            <div id="descargas" className="mt-6 flex flex-wrap items-center gap-3">
              <a
                href={PASSENGER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl bg-[#FFD000] px-6 py-3.5 text-sm font-extrabold text-[#141824] transition hover:bg-[#E5BA00]"
              >
                <Download className="h-4 w-4" />
                Descargar App Pasajero (APK)
              </a>
              <a
                href={DRIVER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl border border-[#E6E7EB] bg-white px-6 py-3.5 text-sm font-bold text-[#0F131A] transition hover:border-[#0F131A] hover:bg-[#F7F7F5]"
              >
                App Conductor Taxi (APK)
              </a>
            </div>
          </div>

          <div className="lg:col-span-6">
            <div className="relative aspect-[4/3] overflow-hidden rounded-[20px] bg-[#141824] shadow-[0_30px_60px_-20px_rgba(15,19,26,0.22)]">
              <img
                src="/images/tena-hero-taxi.jpg"
                alt="Taxi oficial circulando junto al Río Tena en Napo, Ecuador"
                className="h-full w-full object-cover"
              />
              <div className="absolute bottom-4 left-4 right-4 flex items-center justify-between gap-4 rounded-xl border border-white/15 bg-[#141824]/85 px-4 py-3.5 text-white backdrop-blur-md">
                <div>
                  <div className="text-[13px] font-bold">
                    Red de Taxis Habilitados · Cantón Tena
                  </div>
                  <div className="text-[11.5px] text-white/70">
                    Monitoreo GPS continuo y control de calidad municipal
                  </div>
                </div>
                <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full border border-[#00C875]/35 bg-[#00C875]/15 px-2.5 py-1 text-[11px] font-bold text-[#00C875]">
                  <span className="h-1.5 w-1.5 rounded-full bg-[#00C875]" />
                  Operativo 24/7
                </span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Franja Métrica Suiza */}
      <section className="border-b border-[#E6E7EB] bg-[#F7F7F5]">
        <div className="mx-auto grid max-w-[1200px] grid-cols-2 px-6 lg:grid-cols-4">
          {[
            ['100%', 'Unidades de taxi con revisión documental'],
            ['4 dígitos', 'Código PIN obligatorio para iniciar cada carrera'],
            [
              '5 roles',
              'Dirección, Tesorería, Moderación, Publicidad y Auditoría',
            ],
            ['0% motos', 'Plataforma exclusiva para taxismo formal de Tena'],
          ].map(([val, lbl], idx) => (
            <div
              key={val}
              className={`border-[#E6E7EB] py-8 px-4 lg:px-6 ${
                idx < 3 ? 'lg:border-r' : ''
              }`}
            >
              <div className="text-3xl font-extrabold tracking-tight tabular-nums text-[#0F131A]">
                {val}
              </div>
              <div className="mt-1 text-[13px] font-medium text-[#6E7685]">
                {lbl}
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Visor Interactivo del Teléfono Android */}
      <section id="plataforma" className="py-20 lg:py-24">
        <div className="mx-auto max-w-[1200px] px-6">
          <div className="max-w-[620px]">
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#018A26]">
              <span className="inline-block h-0.5 w-5 bg-[#018A26]" />
              Ecosistema Móvil Nativo
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#0F131A] sm:text-4xl">
              Dos aplicaciones Android diseñadas para operar bajo el sol de la
              Amazonía
            </h2>
            <p className="mt-3.5 text-base text-[#3A4250]">
              Alto contraste WCAG AAA, tipografía Manrope con cifras tabulares y
              sincronización en tiempo real con la consola del GAD.
            </p>
          </div>

          <div className="mt-12 grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-7">
              <div className="mb-7 inline-flex rounded-[11px] bg-[#EAEBEF] p-1">
                <button
                  type="button"
                  onClick={() => setPhoneMode('passenger')}
                  className={`rounded-lg px-4 py-2 text-[13px] font-bold transition ${
                    phoneMode === 'passenger'
                      ? 'bg-white text-[#0F131A] shadow-sm'
                      : 'text-[#3A4250]'
                  }`}
                >
                  App Pasajero
                </button>
                <button
                  type="button"
                  onClick={() => setPhoneMode('driver')}
                  className={`rounded-lg px-4 py-2 text-[13px] font-bold transition ${
                    phoneMode === 'driver'
                      ? 'bg-white text-[#0F131A] shadow-sm'
                      : 'text-[#3A4250]'
                  }`}
                >
                  App Conductor Taxi
                </button>
              </div>

              <div className="border-t border-[#E6E7EB]">
                {PHONE_MODES[phoneMode].features.map((f) => (
                  <div
                    key={f.idx}
                    className="grid grid-cols-[44px_1fr] gap-4 border-b border-[#E6E7EB] py-5"
                  >
                    <div className="pt-0.5 text-xs font-extrabold text-[#018A26]">
                      {f.idx}
                    </div>
                    <div>
                      <h3 className="text-base font-extrabold tracking-tight text-[#0F131A]">
                        {f.title}
                      </h3>
                      <p className="mt-1 text-sm leading-relaxed text-[#3A4250]">
                        {f.desc}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {/* Mockup realista Android */}
            <div className="flex justify-center lg:col-span-5">
              <div className="w-[318px] rounded-[38px] bg-[#10131C] p-3 shadow-[0_36px_70px_-20px_rgba(15,19,26,0.35)]">
                <div className="flex min-h-[540px] flex-col overflow-hidden rounded-[28px] bg-[#F7F7F7]">
                  {phoneMode === 'passenger' ? (
                    <>
                      <div className="bg-[#141824] px-4 pb-4 pt-4 text-white">
                        <div className="mb-3 flex justify-between text-[11px] text-white/60">
                          <span>9:41</span>
                          <span>Tena · GPS Activo</span>
                        </div>
                        <div className="text-[11px] font-bold tracking-wider text-[#FFD000]">
                          TAXI OFICIAL EN CAMINO
                        </div>
                        <div className="mt-0.5 text-lg font-extrabold">
                          Llega en 3 minutos
                        </div>
                      </div>
                      <div className="flex flex-1 flex-col gap-3 p-4">
                        <div className="flex items-center justify-between rounded-xl bg-[#141824] px-3.5 py-3 text-white">
                          <div>
                            <div className="text-[10px] font-bold text-white/65">
                              TU PIN DE SEGURIDAD
                            </div>
                            <div className="text-[11px] text-[#FFD000]">
                              Compártelo al abordar
                            </div>
                          </div>
                          <div className="flex gap-1 tabular-nums">
                            {['4', '8', '2', '9'].map((d) => (
                              <span
                                key={d}
                                className="flex h-7 w-6 items-center justify-center rounded-md bg-[#FFD000] text-sm font-extrabold text-[#141824]"
                              >
                                {d}
                              </span>
                            ))}
                          </div>
                        </div>
                        <div className="rounded-xl border border-[#E6E7EB] bg-white p-3.5">
                          <div className="flex items-center justify-between">
                            <div>
                              <div className="text-sm font-extrabold text-[#0F131A]">
                                Carlos Andi · 9.9 / 10
                              </div>
                              <div className="text-[11.5px] text-[#6E7685]">
                                Coop. Taxis Tena · Chevrolet Sail
                              </div>
                            </div>
                            <span className="rounded-md bg-[#FFD000] px-2 py-1 text-[11px] font-extrabold tabular-nums text-[#141824]">
                              NAA-4821
                            </span>
                          </div>
                        </div>
                        <div className="flex items-center justify-between rounded-xl border border-[#E6E7EB] bg-white p-3.5">
                          <div>
                            <div className="text-[11px] text-[#6E7685]">
                              Destino
                            </div>
                            <div className="text-[13px] font-bold text-[#0F131A]">
                              Malecón Escénico de Tena
                            </div>
                          </div>
                          <div className="text-lg font-extrabold tabular-nums text-[#018A26]">
                            $1.75
                          </div>
                        </div>
                        <div className="mt-auto grid grid-cols-2 gap-2">
                          <div className="rounded-xl border border-[#E6E7EB] bg-white py-2.5 text-center text-xs font-bold text-[#0F131A]">
                            Chat en vivo
                          </div>
                          <div className="rounded-xl bg-[#FCEEEE] py-2.5 text-center text-xs font-extrabold text-[#B3261E]">
                            Botón SOS
                          </div>
                        </div>
                      </div>
                    </>
                  ) : (
                    <>
                      <div className="bg-[#141824] px-4 pb-4 pt-4 text-white">
                        <div className="mb-3 flex justify-between text-[11px] text-white/60">
                          <span>9:41</span>
                          <span>En Servicio · Tena</span>
                        </div>
                        <div className="text-[11px] font-bold tracking-wider text-[#00C875]">
                          ● CONECTADO · RECIBIENDO CARRERAS
                        </div>
                        <div className="mt-0.5 text-lg font-extrabold">
                          Jagoo Conductor Tena
                        </div>
                      </div>
                      <div className="flex flex-1 flex-col gap-3 p-4">
                        <div className="grid grid-cols-2 gap-2.5">
                          <div className="rounded-xl border border-[#C5E6D0] bg-[#EAF6EE] p-3.5">
                            <div className="text-[11px] font-bold text-[#016E1E]">
                              HOY
                            </div>
                            <div className="mt-1 text-xl font-extrabold tabular-nums text-[#0F131A]">
                              $38.40
                            </div>
                          </div>
                          <div className="rounded-xl border border-[#E6E7EB] bg-white p-3.5">
                            <div className="text-[11px] font-bold text-[#6E7685]">
                              CARRERAS
                            </div>
                            <div className="mt-1 text-xl font-extrabold tabular-nums text-[#0F131A]">
                              14
                            </div>
                          </div>
                        </div>
                        <div className="rounded-xl border border-[#E6E7EB] bg-white p-3.5">
                          <div className="text-[11px] font-extrabold text-[#018A26]">
                            NUEVA SOLICITUD · 450 M
                          </div>
                          <div className="mt-1 text-sm font-extrabold text-[#0F131A]">
                            Parque Central → Terminal Terrestre
                          </div>
                          <div className="mt-0.5 text-xs tabular-nums text-[#6E7685]">
                            3.2 km · Pago con Billetera · $2.40
                          </div>
                          <div className="mt-3 rounded-xl bg-[#141824] py-2.5 text-center text-xs font-extrabold text-[#FFD000]">
                            Aceptar carrera
                          </div>
                        </div>
                        <div className="mt-auto flex items-center justify-between rounded-xl border border-[#E6E7EB] bg-white p-3.5">
                          <span className="text-xs font-bold text-[#0F131A]">
                            Saldo disponible para retiro
                          </span>
                          <span className="text-sm font-extrabold tabular-nums text-[#018A26]">
                            $112.50
                          </span>
                        </div>
                      </div>
                    </>
                  )}
                </div>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Seguridad y Gobernanza */}
      <section
        id="seguridad"
        className="border-y border-[#E6E7EB] bg-[#F7F7F5] py-20 lg:py-24"
      >
        <div className="mx-auto grid max-w-[1200px] items-center gap-14 px-6 lg:grid-cols-2">
          <div className="overflow-hidden rounded-[18px] shadow-[0_24px_48px_-24px_rgba(15,19,26,0.28)]">
            <img
              src="/images/tena-verified-driver.jpg"
              alt="Conductor profesional de taxi oficial en Tena"
              className="h-[420px] w-full object-cover"
            />
          </div>

          <div>
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#018A26]">
              <span className="inline-block h-0.5 w-5 bg-[#018A26]" />
              Seguridad y Gobernanza
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#0F131A] sm:text-4xl">
              Confianza real para la ciudadanía y control total para el
              Municipio
            </h2>
            <p className="mt-4 text-[15.5px] leading-relaxed text-[#3A4250]">
              Ningún vehículo puede conectarse sin aprobación previa en la
              Consola Administrativa. Cada recarga, comisión, retiro bancario y
              carrera queda respaldada en auditoría inmutable.
            </p>
            <div className="mt-6 border-t border-[#E6E7EB]">
              {[
                [
                  '01',
                  'Verificación documental previa',
                  'Cédula, licencia profesional tipo C y foto del taxi revisados por Moderación antes de activar al conductor.',
                ],
                [
                  '02',
                  'Tesorería transparente y auditable',
                  'Recargas por transferencia bancaria y retiros de taxistas conciliados con comprobante digital visible en ambas apps.',
                ],
                [
                  '03',
                  'Publicidad local y comunicados del GAD',
                  'Banners y videos gestionados desde el panel web sin recompilar las aplicaciones.',
                ],
              ].map(([idx, title, desc]) => (
                <div
                  key={idx}
                  className="grid grid-cols-[44px_1fr] gap-4 border-b border-[#E6E7EB] py-5"
                >
                  <div className="pt-0.5 text-xs font-extrabold text-[#018A26]">
                    {idx}
                  </div>
                  <div>
                    <h3 className="text-base font-extrabold text-[#0F131A]">
                      {title}
                    </h3>
                    <p className="mt-1 text-sm leading-relaxed text-[#3A4250]">
                      {desc}
                    </p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </div>
      </section>

      {/* Cooperativas y Conductores */}
      <section
        id="conductores"
        className="border-y border-slate-200/80 bg-gradient-to-b from-[#F4F9F6] to-white py-20 text-slate-900 lg:py-24"
      >
        <div className="mx-auto grid max-w-[1200px] items-center gap-12 px-6 lg:grid-cols-2">
          <div>
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#0B5D2E]">
              <span className="inline-block h-0.5 w-5 bg-[#0B5D2E]" />
              Conductores y Cooperativas · Tena
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-slate-900 sm:text-4xl">
              Conduce con respaldo y gana más en cada carrera
            </h2>
            <p className="mt-4 text-[15.5px] leading-relaxed text-slate-600">
              Recibe solicitudes cercanas al instante, cobra en efectivo o
              billetera y retira tus ganancias directo a tu cuenta bancaria con
              total transparencia.
            </p>

            <div className="mt-7 grid gap-3">
              <div className="rounded-2xl border border-slate-200/90 bg-white p-4 shadow-[0_2px_10px_rgba(15,23,42,0.03)]">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold text-slate-900">
                    Comisión clara del 15%
                  </span>
                  <span className="rounded-full bg-emerald-50 px-2.5 py-0.5 text-[11px] font-bold text-[#0B5D2E]">
                    85% neto para ti
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-slate-500">
                  Visualiza en tiempo real tus ingresos del día, tu total
                  acumulado y el detalle exacto de cada viaje.
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200/90 bg-white p-4 shadow-[0_2px_10px_rgba(15,23,42,0.03)]">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold text-slate-900">
                    Despacho inteligente por cercanía
                  </span>
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                    Menos km vacíos
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-slate-500">
                  La plataforma asigna las carreras primero al taxi disponible
                  más cercano al pasajero en todo el cantón.
                </p>
              </div>

              <div className="rounded-2xl border border-slate-200/90 bg-white p-4 shadow-[0_2px_10px_rgba(15,23,42,0.03)]">
                <div className="flex items-center justify-between">
                  <span className="text-sm font-bold text-slate-900">
                    Retiros directos a tu banco
                  </span>
                  <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-[11px] font-semibold text-slate-700">
                    Desde $5.00
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-slate-500">
                  Solicita el pago de tus viajes con billetera desde la app y
                  recibe tu comprobante oficial de Tesorería.
                </p>
              </div>
            </div>

            <div className="mt-7 flex flex-wrap items-center gap-3">
              <a
                href={DRIVER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl bg-[#0B5D2E] px-6 py-3.5 text-sm font-bold text-white shadow-sm transition hover:bg-[#084924]"
              >
                <Download className="h-4 w-4" />
                Descargar App Conductor (APK)
              </a>
              <Link
                href="/login"
                className="inline-flex items-center rounded-xl border border-slate-200 bg-white px-5 py-3.5 text-sm font-semibold text-slate-700 transition hover:bg-slate-50"
              >
                Acceso administrativo
              </Link>
            </div>
          </div>

          <div className="relative overflow-hidden rounded-[22px] border border-slate-200/90 bg-white shadow-[0_20px_50px_-20px_rgba(15,23,42,0.16)]">
            <img
              src="/images/tena-amazon-bridge.jpg"
              alt="Panorámica de la ciudad de Tena y el Río Tena, Napo"
              className="h-[460px] w-full object-cover"
            />
            <div className="absolute bottom-4 left-4 right-4 grid grid-cols-3 gap-2 rounded-2xl border border-white/80 bg-white/95 p-3.5 shadow-lg backdrop-blur-md">
              <div>
                <p className="text-[11px] font-semibold text-slate-500">Flota</p>
                <p className="text-sm font-extrabold text-slate-900">100% Taxis</p>
              </div>
              <div>
                <p className="text-[11px] font-semibold text-slate-500">Ganancia</p>
                <p className="text-sm font-extrabold text-[#0B5D2E]">85% neto</p>
              </div>
              <div>
                <p className="text-[11px] font-semibold text-slate-500">Retiros</p>
                <p className="text-sm font-extrabold text-slate-900">Desde $5</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Footer Institucional */}
      <footer className="border-t border-slate-200 bg-slate-50 py-14 text-[13px] text-slate-600">
        <div className="mx-auto max-w-[1200px] px-6">
          <div className="grid gap-9 border-b border-slate-200 pb-10 lg:grid-cols-4">
            <div className="lg:col-span-1">
              <div className="flex items-center gap-3">
                <img
                  src="/tena-escudo.png"
                  alt="Escudo del Cantón Tena"
                  className="h-10 w-10 object-contain"
                />
                <div>
                  <div className="text-sm font-extrabold text-slate-900">
                    Jagoo Ride · GAD Tena
                  </div>
                  <div className="text-[11px] font-semibold text-[#0B5D2E]">
                    Alcaldía de la DIGNIDAD
                  </div>
                </div>
              </div>
              <p className="mt-3.5 leading-relaxed text-slate-500">
                Plataforma oficial de despacho, seguridad ciudadana y control de
                movilidad exclusiva para taxis autorizados del cantón Tena.
              </p>
            </div>
            <div>
              <div className="mb-3 font-bold text-slate-900">Aplicaciones</div>
              <div className="grid gap-2">
                <a href={PASSENGER_APK_URL} className="hover:text-[#0B5D2E]">
                  App Pasajero (Android APK)
                </a>
                <a href={DRIVER_APK_URL} className="hover:text-[#0B5D2E]">
                  App Conductor (Android APK)
                </a>
              </div>
            </div>
            <div>
              <div className="mb-3 font-bold text-slate-900">Administración</div>
              <div className="grid gap-2">
                <Link href="/login" className="hover:text-[#0B5D2E]">
                  Consola GAD (5 Roles)
                </Link>
                <a href="#seguridad" className="hover:text-[#0B5D2E]">
                  Protocolo de Seguridad
                </a>
                <a href="#conductores" className="hover:text-[#0B5D2E]">
                  Cooperativas de Taxis
                </a>
              </div>
            </div>
            <div>
              <div className="mb-3 font-bold text-slate-900">Cobertura</div>
              <div className="grid gap-2 text-slate-500">
                <span>Tena Urbano y Parroquias</span>
                <span>Terminal Terrestre · Malecón</span>
                <span>Universidad Ikiam · Archidona</span>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-6 text-xs text-slate-400">
            <span>© 2026 Jagoo Ride · Edición Institucional GAD Municipal de Tena</span>
            <span>Cumplimiento LOPDP · Datos alojados en nube institucional</span>
          </div>
        </div>
      </footer>
    </div>
  )
}
