'use client'

import { useState } from 'react'
import Link from 'next/link'
import { Download } from 'lucide-react'

const PASSENGER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-passenger.apk'
const DRIVER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-driver.apk'

const PHONE_MODES = {
  passenger: {
    features: [
      {
        idx: '01',
        title: 'Tarifa estimada antes de viajar',
        desc: 'Conoce el valor referencial de tu recorrido en Tena antes de confirmar el taxi, con total claridad para ciudadanos y turistas.',
      },
      {
        idx: '02',
        title: 'Código PIN de 4 dígitos',
        desc: 'El viaje solo inicia cuando el conductor verifica el PIN único del pasajero. Protección real en cada traslado.',
      },
      {
        idx: '03',
        title: 'Efectivo o billetera digital',
        desc: 'Paga directamente al conductor o utiliza saldo recargable con historial verificado y comprobante digital.',
      },
    ],
  },
  driver: {
    features: [
      {
        idx: '01',
        title: 'Despacho por cercanía con GPS en vivo',
        desc: 'Las solicitudes se asignan primero al taxi habilitado más cercano al pasajero, reduciendo recorridos vacíos.',
      },
      {
        idx: '02',
        title: 'Control claro de ingresos y viajes',
        desc: 'Visualiza el resumen diario, semanal y mensual de tus carreras desde una pantalla limpia y fácil de leer.',
      },
      {
        idx: '03',
        title: 'Diseñada para conducir sin distracciones',
        desc: 'Botones amplios, contraste verde y amarillo municipal para visibilidad bajo el sol y publicidad solo fuera de viaje.',
      },
    ],
  },
}

const MUNICIPAL_BENEFITS = [
  {
    icon: '/icons/tena-v2/conductores/inicio.svg',
    title: 'Ordenamiento del taxismo formal',
    desc: 'Plataforma exclusiva para unidades autorizadas (0% informalidad y 0% motos). Solo operan conductores aprobados por el GAD.',
  },
  {
    icon: '/icons/tena-v2/pasajeros/seguridad.svg',
    title: 'Seguridad ciudadana integrada',
    desc: 'Verificación de identidad previa, seguimiento GPS en vivo, código PIN de abordaje y acceso directo a ECU 911 y contactos de confianza.',
  },
  {
    icon: '/icons/tena-v2/conductores/viajes.svg',
    title: 'Estadísticas para planificación urbana',
    desc: 'Información agregada de demanda, horarios pico y zonas de mayor movilidad en Tena con reportes exportables para toma de decisiones.',
  },
  {
    icon: '/icons/tena-v2/pasajeros/configuracion.svg',
    title: 'Consola municipal con 5 roles aislados',
    desc: 'Acceso independiente para Dirección, Moderación, Tesorería, Publicidad y Auditoría, con trazabilidad completa en español.',
  },
  {
    icon: '/icons/tena-v2/conductores/solicitud.svg',
    title: 'Canal propio de comunicados y publicidad',
    desc: 'Difunde campañas municipales, avisos viales o publicidad local en formato imagen o video sin recompilar las aplicaciones.',
  },
  {
    icon: '/icons/tena-v2/conductores/aprobado.svg',
    title: 'A disposición del GAD Municipal',
    desc: 'Condiciones de operación, tarifas referenciales y reglas del servicio configurables según la ordenanza y decisión institucional.',
  },
]

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [phoneMode, setPhoneMode] = useState<'passenger' | 'driver'>('passenger')

  return (
    <div className="min-h-screen bg-white text-[#13261B] selection:bg-[#F2B705] selection:text-[#13261B]">
      {/* Navegación Minimalista */}
      <header className="sticky top-0 z-50 border-b border-[#E0E9E3] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-[76px] max-w-[1200px] items-center justify-between gap-6 px-6">
          <a href="#inicio" className="flex items-center gap-3">
            <img
              src="/tena-se-mueve-mark.png"
              alt="Logo Tena Se Mueve"
              className="h-10 w-10 object-contain"
            />
            <div className="leading-tight">
              <span className="block text-[15px] font-extrabold tracking-tight text-[#13261B]">
                Tena Se Mueve
              </span>
              <span className="block text-[11px] font-semibold text-[#00783A]">
                GAD Municipal de Tena
              </span>
            </div>
            <div className="hidden h-7 w-px bg-[#E0E9E3] sm:block" />
            <img
              src="/tena-escudo.png"
              alt="Escudo del Cantón Tena"
              className="hidden h-8 w-8 object-contain opacity-95 sm:block"
            />
          </a>

          <nav className="hidden items-center gap-8 text-[13.5px] font-semibold text-[#3E5247] md:flex">
            <a href="#beneficios" className="transition hover:text-[#00783A]">
              Beneficios GAD
            </a>
            <a href="#plataforma" className="transition hover:text-[#00783A]">
              Aplicaciones
            </a>
            <a href="#seguridad" className="transition hover:text-[#00783A]">
              Seguridad
            </a>
            <a href="#descargas" className="transition hover:text-[#00783A]">
              Descargas
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href="#descargas"
              className="hidden rounded-[10px] border border-[#CFE0D6] px-4 py-2.5 text-[13px] font-bold text-[#005A2B] transition hover:border-[#00783A] hover:bg-[#F5F8F6] sm:inline-flex"
            >
              Descargar Apps
            </a>
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex rounded-[10px] bg-[#00783A] px-4 py-2.5 text-[13px] font-bold text-white transition hover:bg-[#005A2B]"
            >
              {isAdmin ? 'Ir al Panel' : 'Consola GAD'}
            </Link>
          </div>
        </div>
      </header>

      {/* Hero Editorial Limpio */}
      <section id="inicio" className="border-b border-[#E0E9E3] bg-white py-16 lg:py-24">
        <div className="mx-auto grid max-w-[1200px] items-center gap-12 px-6 lg:grid-cols-12">
          <div className="lg:col-span-6">
            <div className="mb-4 inline-flex items-center gap-2 rounded-full bg-[#E9F5EE] px-3 py-1 text-xs font-bold text-[#005A2B] ring-1 ring-[#C7E5D4]">
              <span className="h-2 w-2 rounded-full bg-[#F2B705]" />
              Propuesta de Movilidad · Cantón Tena
            </div>

            <h1 className="text-4xl font-extrabold leading-[1.06] tracking-[-0.03em] text-[#13261B] sm:text-[52px]">
              Movilidad segura y ordenada para Tena.
            </h1>

            <p className="mt-5 max-w-[520px] text-[16px] leading-relaxed text-[#465A50]">
              Ecosistema digital puesto a disposición del GAD Municipal de Tena
              para conectar a la ciudadanía y turistas con taxis oficiales,
              verificación por código PIN, monitoreo en vivo y control
              institucional transparente.
            </p>

            <div id="descargas" className="mt-8 flex flex-wrap items-center gap-3">
              <a
                href={PASSENGER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-6 py-3.5 text-sm font-bold text-white shadow-sm transition hover:bg-[#005A2B]"
              >
                <Download className="h-4 w-4" />
                Descargar App Pasajero
              </a>
              <a
                href={DRIVER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl border border-[#F2B705] bg-[#FFF7DA] px-6 py-3.5 text-sm font-bold text-[#13261B] transition hover:bg-[#FCEFB8]"
              >
                <Download className="h-4 w-4 text-[#005A2B]" />
                App Conductor Taxi
              </a>
            </div>

            <div className="mt-8 flex flex-wrap items-center gap-x-6 gap-y-2 border-t border-[#EBF1ED] pt-6 text-xs font-semibold text-[#55685E]">
              <span className="inline-flex items-center gap-1.5">
                <span className="h-1.5 w-1.5 rounded-full bg-[#00783A]" />
                100% taxis autorizados
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-1.5 w-1.5 rounded-full bg-[#F2B705]" />
                Código PIN y ECU 911
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="h-1.5 w-1.5 rounded-full bg-[#00783A]" />
                Control por roles GAD
              </span>
            </div>
          </div>

          <div className="lg:col-span-6">
            <div className="relative aspect-[4/3] overflow-hidden rounded-[22px] border border-[#E0E9E3] bg-[#F5F8F6] shadow-[0_24px_60px_-20px_rgba(0,90,43,0.16)]">
              <img
                src="/images/tena-hero-taxi.jpg"
                alt="Taxi oficial circulando junto al Río Tena en Napo, Ecuador"
                className="h-full w-full object-cover"
              />
              <div className="absolute bottom-4 left-4 right-4 flex items-center justify-between gap-4 rounded-2xl border border-white/85 bg-white/95 px-4 py-3.5 text-[#13261B] shadow-lg backdrop-blur-md">
                <div>
                  <div className="text-[13px] font-bold text-[#13261B]">
                    Taxis verificados · Cantón Tena
                  </div>
                  <div className="text-[11.5px] text-[#55685E]">
                    Seguimiento GPS en vivo y soporte local
                  </div>
                </div>
                <span className="inline-flex items-center gap-1.5 whitespace-nowrap rounded-full bg-[#E9F5EE] px-2.5 py-1 text-[11px] font-bold text-[#005A2B] ring-1 ring-[#C7E5D4]">
                  <span className="h-1.5 w-1.5 rounded-full bg-[#00783A]" />
                  Operativo 24/7
                </span>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Franja Métrica Institucional */}
      <section className="border-b border-[#E0E9E3] bg-[#F5F8F6]">
        <div className="mx-auto grid max-w-[1200px] grid-cols-2 px-6 lg:grid-cols-4">
          {[
            ['100%', 'Unidades de taxi con revisión documental'],
            ['4 dígitos', 'Código PIN obligatorio al abordar'],
            ['5 roles', 'Gobernanza aislada en la Consola GAD'],
            ['0% motos', 'Exclusivo para el taxismo formal de Tena'],
          ].map(([val, lbl], idx) => (
            <div
              key={val}
              className={`border-[#DCE6E0] py-8 px-4 lg:px-6 ${
                idx < 3 ? 'lg:border-r' : ''
              }`}
            >
              <div className="text-3xl font-extrabold tracking-tight tabular-nums text-[#005A2B]">
                {val}
              </div>
              <div className="mt-1 text-[13px] font-medium text-[#55685E]">
                {lbl}
              </div>
            </div>
          ))}
        </div>
      </section>

      {/* Beneficios para el GAD Municipal de Tena */}
      <section id="beneficios" className="border-b border-[#E0E9E3] bg-white py-20 lg:py-24">
        <div className="mx-auto max-w-[1200px] px-6">
          <div className="max-w-[680px]">
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#00783A]">
              <span className="inline-block h-1 w-6 rounded-full bg-[#F2B705]" />
              Valor para la Ciudad y el Municipio
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#13261B] sm:text-4xl">
              Beneficios directos para el GAD Municipal de Tena
            </h2>
            <p className="mt-3.5 text-[15.5px] leading-relaxed text-[#465A50]">
              Una herramienta tecnológica propia y adaptable, pensada para
              fortalecer la seguridad ciudadana, apoyar al taxismo formal y
              entregar control real al municipio sin imponer esquemas rígidos.
            </p>
          </div>

          <div className="mt-12 grid gap-5 md:grid-cols-2 lg:grid-cols-3">
            {MUNICIPAL_BENEFITS.map((item) => (
              <div
                key={item.title}
                className="flex flex-col rounded-2xl border border-[#E0E9E3] bg-[#F9FCFA] p-6 transition hover:border-[#00783A]/40 hover:bg-white hover:shadow-[0_12px_32px_-16px_rgba(0,90,43,0.18)]"
              >
                <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-xl border border-[#DCE6E0] bg-white p-2.5 shadow-xs">
                  <img
                    src={item.icon}
                    alt=""
                    className="h-full w-full object-contain"
                  />
                </div>
                <h3 className="text-[16px] font-extrabold tracking-tight text-[#13261B]">
                  {item.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[#465A50]">
                  {item.desc}
                </p>
              </div>
            ))}
          </div>

          {/* Nota institucional clara sobre modelo económico */}
          <div className="mt-10 flex flex-col items-start justify-between gap-4 rounded-2xl border border-[#F2B705]/60 bg-[#FFF9E6] p-6 sm:flex-row sm:items-center">
            <div>
              <div className="text-xs font-extrabold uppercase tracking-wider text-[#005A2B]">
                Modelo institucional flexible
              </div>
              <p className="mt-1 text-sm font-medium leading-relaxed text-[#2D3B32]">
                Tena Se Mueve no impone cobros ni porcentajes fijos en esta
                etapa: las condiciones de operación y uso quedan a entera
                disposición del GAD Municipal de Tena.
              </p>
            </div>
            <Link
              href="/login"
              className="whitespace-nowrap rounded-xl bg-[#00783A] px-5 py-2.5 text-xs font-bold text-white transition hover:bg-[#005A2B]"
            >
              Revisar Consola GAD
            </Link>
          </div>
        </div>
      </section>

      {/* Visor Interactivo de las Aplicaciones Android */}
      <section id="plataforma" className="bg-[#F5F8F6] py-20 lg:py-24">
        <div className="mx-auto max-w-[1200px] px-6">
          <div className="max-w-[620px]">
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#00783A]">
              <span className="inline-block h-1 w-6 rounded-full bg-[#F2B705]" />
              Aplicaciones Android Nativas
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#13261B] sm:text-4xl">
              Dos aplicaciones listas para la ciudadanía y los conductores
            </h2>
            <p className="mt-3.5 text-base text-[#465A50]">
              Identidad visual verde y amarillo municipal, íconos oficiales
              ilustrados y sincronización en tiempo real con la consola web.
            </p>
          </div>

          <div className="mt-12 grid items-center gap-12 lg:grid-cols-12">
            <div className="lg:col-span-7">
              <div className="mb-7 inline-flex rounded-[11px] border border-[#DCE6E0] bg-white p-1">
                <button
                  type="button"
                  onClick={() => setPhoneMode('passenger')}
                  className={`rounded-lg px-4 py-2 text-[13px] font-bold transition ${
                    phoneMode === 'passenger'
                      ? 'bg-[#00783A] text-white shadow-sm'
                      : 'text-[#3E5247] hover:text-[#13261B]'
                  }`}
                >
                  App Pasajero
                </button>
                <button
                  type="button"
                  onClick={() => setPhoneMode('driver')}
                  className={`rounded-lg px-4 py-2 text-[13px] font-bold transition ${
                    phoneMode === 'driver'
                      ? 'bg-[#00783A] text-white shadow-sm'
                      : 'text-[#3E5247] hover:text-[#13261B]'
                  }`}
                >
                  App Conductor Taxi
                </button>
              </div>

              <div className="border-t border-[#D7E2DC]">
                {PHONE_MODES[phoneMode].features.map((f) => (
                  <div
                    key={f.idx}
                    className="grid grid-cols-[44px_1fr] gap-4 border-b border-[#D7E2DC] py-5"
                  >
                    <div className="pt-0.5 text-xs font-extrabold text-[#00783A]">
                      {f.idx}
                    </div>
                    <div>
                      <h3 className="text-base font-extrabold tracking-tight text-[#13261B]">
                        {f.title}
                      </h3>
                      <p className="mt-1 text-sm leading-relaxed text-[#465A50]">
                        {f.desc}
                      </p>
                    </div>
                  </div>
                ))}
              </div>
            </div>

            {/* Mockup Android armonizado en verde municipal y amarillo */}
            <div className="flex justify-center lg:col-span-5">
              <div className="w-[318px] rounded-[38px] bg-[#0B2E1B] p-3 shadow-[0_36px_70px_-20px_rgba(0,90,43,0.32)]">
                <div className="flex min-h-[540px] flex-col overflow-hidden rounded-[28px] bg-[#F5F8F6]">
                  {phoneMode === 'passenger' ? (
                    <>
                      <div className="bg-[#00783A] px-4 pb-4 pt-4 text-white">
                        <div className="mb-3 flex justify-between text-[11px] text-white/75">
                          <span>9:41</span>
                          <span>Tena · GPS Activo</span>
                        </div>
                        <div className="text-[11px] font-bold tracking-wider text-[#F2B705]">
                          TAXI OFICIAL EN CAMINO
                        </div>
                        <div className="mt-0.5 text-lg font-extrabold">
                          Llega en 3 minutos
                        </div>
                      </div>
                      <div className="flex flex-1 flex-col gap-3 p-4">
                        <div className="flex items-center justify-between rounded-xl bg-[#005A2B] px-3.5 py-3 text-white">
                          <div>
                            <div className="text-[10px] font-bold text-white/80">
                              TU PIN DE SEGURIDAD
                            </div>
                            <div className="text-[11px] text-[#F2B705]">
                              Compártelo al abordar
                            </div>
                          </div>
                          <div className="flex gap-1 tabular-nums">
                            {['4', '8', '2', '9'].map((d) => (
                              <span
                                key={d}
                                className="flex h-7 w-6 items-center justify-center rounded-md bg-[#F2B705] text-sm font-extrabold text-[#13261B]"
                              >
                                {d}
                              </span>
                            ))}
                          </div>
                        </div>
                        <div className="rounded-xl border border-[#E0E9E3] bg-white p-3.5">
                          <div className="flex items-center justify-between">
                            <div>
                              <div className="text-sm font-extrabold text-[#13261B]">
                                Carlos Andi · 9.9 / 10
                              </div>
                              <div className="text-[11.5px] text-[#55685E]">
                                Coop. Taxis Tena · Kia Rio
                              </div>
                            </div>
                            <span className="rounded-md bg-[#F2B705] px-2 py-1 text-[11px] font-extrabold tabular-nums text-[#13261B]">
                              NAA-4821
                            </span>
                          </div>
                        </div>
                        <div className="flex items-center justify-between rounded-xl border border-[#E0E9E3] bg-white p-3.5">
                          <div>
                            <div className="text-[11px] text-[#55685E]">
                              Destino
                            </div>
                            <div className="text-[13px] font-bold text-[#13261B]">
                              Malecón Escénico de Tena
                            </div>
                          </div>
                          <div className="text-lg font-extrabold tabular-nums text-[#00783A]">
                            $1.75
                          </div>
                        </div>
                        <div className="mt-auto grid grid-cols-2 gap-2">
                          <div className="rounded-xl border border-[#E0E9E3] bg-white py-2.5 text-center text-xs font-bold text-[#13261B]">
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
                      <div className="bg-[#00783A] px-4 pb-4 pt-4 text-white">
                        <div className="mb-3 flex justify-between text-[11px] text-white/75">
                          <span>9:41</span>
                          <span>En Servicio · Tena</span>
                        </div>
                        <div className="text-[11px] font-bold tracking-wider text-[#F2B705]">
                          ● CONECTADO · RECIBIENDO CARRERAS
                        </div>
                        <div className="mt-0.5 text-lg font-extrabold">
                          Tena Se Mueve Conductor
                        </div>
                      </div>
                      <div className="flex flex-1 flex-col gap-3 p-4">
                        <div className="grid grid-cols-2 gap-2.5">
                          <div className="rounded-xl border border-[#C7E5D4] bg-[#E9F5EE] p-3.5">
                            <div className="text-[11px] font-bold text-[#005A2B]">
                              HOY
                            </div>
                            <div className="mt-1 text-xl font-extrabold tabular-nums text-[#13261B]">
                              $38.40
                            </div>
                          </div>
                          <div className="rounded-xl border border-[#E0E9E3] bg-white p-3.5">
                            <div className="text-[11px] font-bold text-[#55685E]">
                              CARRERAS
                            </div>
                            <div className="mt-1 text-xl font-extrabold tabular-nums text-[#13261B]">
                              14
                            </div>
                          </div>
                        </div>
                        <div className="rounded-xl border border-[#E0E9E3] bg-white p-3.5">
                          <div className="text-[11px] font-extrabold text-[#00783A]">
                            NUEVA SOLICITUD · 450 M
                          </div>
                          <div className="mt-1 text-sm font-extrabold text-[#13261B]">
                            Parque Central → Terminal Terrestre
                          </div>
                          <div className="mt-0.5 text-xs tabular-nums text-[#55685E]">
                            3.2 km · Efectivo · $2.40
                          </div>
                          <div className="mt-3 rounded-xl bg-[#00783A] py-2.5 text-center text-xs font-extrabold text-[#F2B705]">
                            Aceptar carrera
                          </div>
                        </div>
                        <div className="mt-auto flex items-center justify-between rounded-xl border border-[#E0E9E3] bg-white p-3.5">
                          <span className="text-xs font-bold text-[#13261B]">
                            Estado de unidad
                          </span>
                          <span className="rounded-full bg-[#E9F5EE] px-2.5 py-0.5 text-xs font-extrabold text-[#005A2B]">
                            Habilitado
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
        className="border-y border-[#E0E9E3] bg-white py-20 lg:py-24"
      >
        <div className="mx-auto grid max-w-[1200px] items-center gap-14 px-6 lg:grid-cols-2">
          <div className="overflow-hidden rounded-[20px] border border-[#E0E9E3] shadow-[0_24px_48px_-24px_rgba(0,90,43,0.22)]">
            <img
              src="/images/tena-verified-driver.jpg"
              alt="Conductor profesional de taxi oficial en Tena"
              className="h-[420px] w-full object-cover"
            />
          </div>

          <div>
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#00783A]">
              <span className="inline-block h-1 w-6 rounded-full bg-[#F2B705]" />
              Seguridad y Gobernanza
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#13261B] sm:text-4xl">
              Confianza real para la ciudadanía y control total para el
              Municipio
            </h2>
            <p className="mt-4 text-[15.5px] leading-relaxed text-[#465A50]">
              Ningún vehículo puede conectarse sin aprobación previa en la
              Consola Administrativa. Cada validación, registro de viaje y
              movimiento queda respaldado en auditoría inmutable y legible en
              español.
            </p>
            <div className="mt-6 border-t border-[#E0E9E3]">
              {[
                [
                  '01',
                  'Verificación documental previa',
                  'Cédula, licencia profesional tipo C y foto del taxi revisados por Moderación antes de habilitar al conductor.',
                ],
                [
                  '02',
                  'Auditoría clara y trazabilidad',
                  'Historial administrativo ordenado por categorías y fechas para revisión directa de las autoridades.',
                ],
                [
                  '03',
                  'Publicidad local y comunicados del GAD',
                  'Carrusel adaptable de imágenes y videos gestionado desde la web sin recompilar las aplicaciones.',
                ],
              ].map(([idx, title, desc]) => (
                <div
                  key={idx}
                  className="grid grid-cols-[44px_1fr] gap-4 border-b border-[#E0E9E3] py-5"
                >
                  <div className="pt-0.5 text-xs font-extrabold text-[#00783A]">
                    {idx}
                  </div>
                  <div>
                    <h3 className="text-base font-extrabold text-[#13261B]">
                      {title}
                    </h3>
                    <p className="mt-1 text-sm leading-relaxed text-[#465A50]">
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
        className="border-b border-[#E0E9E3] bg-gradient-to-b from-[#F5F8F6] to-white py-20 text-[#13261B] lg:py-24"
      >
        <div className="mx-auto grid max-w-[1200px] items-center gap-12 px-6 lg:grid-cols-2">
          <div>
            <div className="mb-3 inline-flex items-center gap-2 text-[11.5px] font-extrabold uppercase tracking-[0.1em] text-[#00783A]">
              <span className="inline-block h-1 w-6 rounded-full bg-[#F2B705]" />
              Cooperativas de Taxis · Tena
            </div>
            <h2 className="text-3xl font-extrabold leading-tight tracking-[-0.03em] text-[#13261B] sm:text-4xl">
              Respaldo tecnológico para el taxismo autorizado
            </h2>
            <p className="mt-4 text-[15.5px] leading-relaxed text-[#465A50]">
              Ayuda a las cooperativas legales del cantón a competir con
              tecnología moderna, atención más rápida y viajes verificados en
              toda la ciudad y sus parroquias.
            </p>

            <div className="mt-7 grid gap-3">
              <div className="rounded-2xl border border-[#E0E9E3] bg-white p-4 shadow-[0_2px_10px_rgba(0,90,43,0.03)]">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-bold text-[#13261B]">
                    Esquema a disposición del Municipio
                  </span>
                  <span className="rounded-full bg-[#FFF7DA] px-2.5 py-0.5 text-[11px] font-bold text-[#005A2B]">
                    Configurable
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-[#55685E]">
                  Las condiciones de operación para cooperativas y conductores se
                  definen de mutuo acuerdo con el GAD Municipal de Tena.
                </p>
              </div>

              <div className="rounded-2xl border border-[#E0E9E3] bg-white p-4 shadow-[0_2px_10px_rgba(0,90,43,0.03)]">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-bold text-[#13261B]">
                    Despacho inteligente por cercanía
                  </span>
                  <span className="rounded-full bg-[#E9F5EE] px-2.5 py-0.5 text-[11px] font-semibold text-[#005A2B]">
                    Menos km vacíos
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-[#55685E]">
                  Asigna las carreras primero al taxi disponible más cercano al
                  pasajero en todo el cantón, ahorrando combustible y tiempo.
                </p>
              </div>

              <div className="rounded-2xl border border-[#E0E9E3] bg-white p-4 shadow-[0_2px_10px_rgba(0,90,43,0.03)]">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-sm font-bold text-[#13261B]">
                    Registro e historial transparente
                  </span>
                  <span className="rounded-full bg-[#E9F5EE] px-2.5 py-0.5 text-[11px] font-semibold text-[#005A2B]">
                    En tiempo real
                  </span>
                </div>
                <p className="mt-1 text-xs leading-relaxed text-[#55685E]">
                  Cada conductor consulta sus carreras completadas, calificación
                  de usuarios y movimientos con total claridad desde la app.
                </p>
              </div>
            </div>

            <div className="mt-7 flex flex-wrap items-center gap-3">
              <a
                href={DRIVER_APK_URL}
                className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-6 py-3.5 text-sm font-bold text-white shadow-sm transition hover:bg-[#005A2B]"
              >
                <Download className="h-4 w-4" />
                Descargar App Conductor (APK)
              </a>
              <Link
                href="/login"
                className="inline-flex items-center rounded-xl border border-[#CFE0D6] bg-white px-5 py-3.5 text-sm font-semibold text-[#005A2B] transition hover:bg-[#F5F8F6]"
              >
                Acceso administrativo
              </Link>
            </div>
          </div>

          <div className="relative overflow-hidden rounded-[22px] border border-[#E0E9E3] bg-white shadow-[0_20px_50px_-20px_rgba(0,90,43,0.16)]">
            <img
              src="/images/tena-amazon-bridge.jpg"
              alt="Panorámica de la ciudad de Tena y el Río Tena, Napo"
              className="h-[460px] w-full object-cover"
            />
            <div className="absolute bottom-4 left-4 right-4 grid grid-cols-3 gap-2 rounded-2xl border border-white/85 bg-white/95 p-3.5 shadow-lg backdrop-blur-md">
              <div>
                <p className="text-[11px] font-semibold text-[#55685E]">Flota</p>
                <p className="text-sm font-extrabold text-[#13261B]">100% Taxis</p>
              </div>
              <div>
                <p className="text-[11px] font-semibold text-[#55685E]">Control</p>
                <p className="text-sm font-extrabold text-[#00783A]">GAD Tena</p>
              </div>
              <div>
                <p className="text-[11px] font-semibold text-[#55685E]">Seguridad</p>
                <p className="text-sm font-extrabold text-[#13261B]">PIN + 911</p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* Footer Institucional */}
      <footer className="border-t border-[#E0E9E3] bg-[#F5F8F6] py-14 text-[13px] text-[#465A50]">
        <div className="mx-auto max-w-[1200px] px-6">
          <div className="grid gap-9 border-b border-[#D7E2DC] pb-10 lg:grid-cols-4">
            <div className="lg:col-span-1">
              <div className="flex items-center gap-3">
                <img
                  src="/tena-escudo.png"
                  alt="Escudo del Cantón Tena"
                  className="h-10 w-10 object-contain"
                />
                <div>
                  <div className="text-sm font-extrabold text-[#13261B]">
                    Tena Se Mueve · GAD Tena
                  </div>
                  <div className="text-[11px] font-semibold text-[#00783A]">
                    Alcaldía de la DIGNIDAD
                  </div>
                </div>
              </div>
              <p className="mt-3.5 leading-relaxed text-[#55685E]">
                Plataforma de despacho, seguridad ciudadana y control de
                movilidad exclusiva para taxis autorizados del cantón Tena.
              </p>
            </div>
            <div>
              <div className="mb-3 font-bold text-[#13261B]">Aplicaciones</div>
              <div className="grid gap-2">
                <a href={PASSENGER_APK_URL} className="hover:text-[#00783A]">
                  App Pasajero (Android APK)
                </a>
                <a href={DRIVER_APK_URL} className="hover:text-[#00783A]">
                  App Conductor (Android APK)
                </a>
              </div>
            </div>
            <div>
              <div className="mb-3 font-bold text-[#13261B]">Administración</div>
              <div className="grid gap-2">
                <Link href="/login" className="hover:text-[#00783A]">
                  Consola GAD (5 Roles)
                </Link>
                <a href="#beneficios" className="hover:text-[#00783A]">
                  Beneficios Municipales
                </a>
                <a href="#seguridad" className="hover:text-[#00783A]">
                  Protocolo de Seguridad
                </a>
              </div>
            </div>
            <div>
              <div className="mb-3 font-bold text-[#13261B]">Cobertura</div>
              <div className="grid gap-2 text-[#55685E]">
                <span>Tena Urbano y Parroquias</span>
                <span>Terminal Terrestre · Malecón</span>
                <span>Universidad Ikiam · Archidona</span>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-6 text-xs text-[#6B7E74]">
            <span>© 2026 Tena Se Mueve · Propuesta Institucional GAD Municipal de Tena</span>
            <span>Cumplimiento LOPDP · Datos alojados en nube segura</span>
          </div>
        </div>
      </footer>
    </div>
  )
}
