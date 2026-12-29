'use client'

import { useState } from 'react'
import Link from 'next/link'
import {
  ArrowRight,
  CheckCircle2,
  Download,
  Menu,
  ShieldCheck,
  X,
} from 'lucide-react'

const PASSENGER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-passenger.apk'
const DRIVER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-driver.apk'

const JOURNEY_STEPS = [
  {
    step: '01',
    icon: '/icons/tena-v2/pasajeros/inicio.svg',
    title: 'Solicita un taxi oficial',
    desc: 'Indica tu punto de recogida y destino en Tena. Visualiza las unidades habilitadas más cercanas sobre el mapa en tiempo real.',
  },
  {
    step: '02',
    icon: '/icons/tena-v2/conductores/solicitud.svg',
    title: 'Despacho por cercanía',
    desc: 'El sistema notifica primero al taxi disponible más próximo, reduciendo esperas para el ciudadano y kilómetros vacíos para el conductor.',
  },
  {
    step: '03',
    icon: '/icons/tena-v2/pasajeros/seguridad.svg',
    title: 'Abordaje con PIN de 4 dígitos',
    desc: 'El viaje solo inicia cuando el conductor verifica el código PIN único del pasajero, garantizando identidad y unidad correctas.',
  },
  {
    step: '04',
    icon: '/icons/tena-v2/pasajeros/billetera.svg',
    title: 'Seguimiento y pago claro',
    desc: 'Ruta visible durante todo el recorrido, acceso directo a ECU 911, pago en efectivo o billetera digital y calificación al finalizar.',
  },
]

const MUNICIPAL_BENEFITS = [
  {
    icon: '/icons/tena-v2/conductores/inicio.svg',
    title: 'Ordenamiento del taxismo formal',
    desc: 'Exclusivo para taxis autorizados del cantón (0% informalidad y 0% motos). Ninguna unidad se conecta sin aprobación documental previa.',
  },
  {
    icon: '/icons/tena-v2/pasajeros/seguridad.svg',
    title: 'Seguridad ciudadana en cada traslado',
    desc: 'Identidad verificada, placa visible antes de abordar, código PIN obligatorio, botón SOS vinculado a ECU 911 y contactos de confianza.',
  },
  {
    icon: '/icons/tena-v2/conductores/viajes.svg',
    title: 'Indicadores para planificación urbana',
    desc: 'Mapa de demanda, horarios pico y zonas de mayor movilidad en Tena con reportes exportables para la Dirección de Movilidad.',
  },
  {
    icon: '/icons/tena-v2/conductores/solicitud.svg',
    title: 'Canal propio de comunicados y publicidad',
    desc: 'Publica campañas municipales, alertas viales o comercios locales en carrusel adaptable de imagen y video sin recompilar las apps.',
  },
]

const PHONE_MODES = {
  passenger: {
    label: 'App Pasajero',
    apkUrl: PASSENGER_APK_URL,
    apkCta: 'Descargar App Pasajero (APK)',
    features: [
      {
        title: 'Taxis cercanos y tarifa referencial',
        desc: 'Consulta los taxis habilitados alrededor de tu ubicación y el valor estimado del recorrido antes de confirmar.',
      },
      {
        title: 'Código PIN y botón de emergencia',
        desc: 'Cada carrera genera un PIN único de 4 dígitos y mantiene accesible el centro de seguridad y ECU 911 durante el trayecto.',
      },
      {
        title: 'Billetera, historial y navegación rápida',
        desc: 'Accede con un toque a Inicio, Servicios, Viajes y Perfil con una barra inferior fija, clara e ilustrada.',
      },
    ],
  },
  driver: {
    label: 'App Conductor Taxi',
    apkUrl: DRIVER_APK_URL,
    apkCta: 'Descargar App Conductor (APK)',
    features: [
      {
        title: 'Alertas prioritarias sin perder carreras',
        desc: 'Notificaciones visibles con sonido y pantalla de aceptación directa diseñada para operar con seguridad al volante.',
      },
      {
        title: 'Resumen claro de viajes e ingresos',
        desc: 'Consulta tus carreras completadas del día, la semana y el mes sin etiquetas confusas ni distracciones.',
      },
      {
        title: 'Alto contraste municipal para sol amazónico',
        desc: 'Paleta verde esmeralda y dorado de alta legibilidad, botones amplios y publicidad únicamente fuera de viaje.',
      },
    ],
  },
}

const GAD_ROLES = [
  {
    id: 'direccion',
    name: 'Dirección General',
    tag: 'Supervisión integral',
    summary:
      'Visión ejecutiva de la operación en el cantón: flota conectada, cobertura por sectores, métricas de servicio y configuración institucional.',
    permissions: [
      'Tablero general de movilidad en tiempo real',
      'Supervisión de cooperativas y zonas operativas',
      'Gestión de parámetros del servicio según ordenanza',
    ],
  },
  {
    id: 'moderacion',
    name: 'Moderación y Flota',
    tag: 'Control documental',
    summary:
      'Valida la documentación de cada conductor antes de autorizar su ingreso a la plataforma y atiende incidencias o reportes ciudadanos.',
    permissions: [
      'Revisión de cédula, licencia tipo C y fotografía del taxi',
      'Aprobación, suspensión o rehabilitación de unidades',
      'Seguimiento de tickets y calidad de servicio',
    ],
  },
  {
    id: 'tesoreria',
    name: 'Tesorería',
    tag: 'Control financiero',
    summary:
      'Administra recargas de billetera digital, comprobantes verificados y reportes contables con respaldo claro y exportable.',
    permissions: [
      'Validación de transferencias y acreditación de saldos',
      'Conciliación de movimientos de billetera digital',
      'Exportación de reportes financieros ordenados',
    ],
  },
  {
    id: 'publicidad',
    name: 'Publicidad y Comunicados',
    tag: 'Comunicación ciudadana',
    summary:
      'Opera únicamente el módulo de campañas visuales para difundir avisos municipales, turismo local o anuncios de comercios de Tena.',
    permissions: [
      'Subida de imágenes y videos adaptables al carrusel',
      'Programación de vigencia y activación instantánea',
      'Aislamiento estricto: solo accede al módulo de campañas',
    ],
  },
  {
    id: 'auditoria',
    name: 'Auditoría',
    tag: 'Trazabilidad transparente',
    summary:
      'Revisa la línea de tiempo completa de acciones administrativas en español legible, filtrable por categoría y fecha, sin códigos técnicos.',
    permissions: [
      'Historial inmutable de cambios y aprobaciones',
      'Filtros claros por módulo, responsable y periodo',
      'Lectura limpia para informes de transparencia',
    ],
  },
] as const

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [phoneMode, setPhoneMode] = useState<'passenger' | 'driver'>('passenger')
  const [activeRoleId, setActiveRoleId] = useState<(typeof GAD_ROLES)[number]['id']>('direccion')
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)

  const activeRole = GAD_ROLES.find((r) => r.id === activeRoleId) ?? GAD_ROLES[0]
  const currentPhone = PHONE_MODES[phoneMode]

  return (
    <div className="min-h-screen bg-white text-[#102418] selection:bg-[#F2B705] selection:text-[#102418]">
      {/* Cabecera Institucional Blanca */}
      <header className="sticky top-0 z-50 border-b border-[#E2EBE5] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-[76px] max-w-[1200px] items-center justify-between gap-4 px-5 sm:px-6">
          <a href="#inicio" className="flex items-center gap-3">
            <img
              src="/tena-se-mueve-mark.png"
              alt="Logo Tena Se Mueve"
              className="h-10 w-10 object-contain"
            />
            <div className="leading-tight">
              <span className="block text-[15px] font-extrabold tracking-tight text-[#102418]">
                Tena Se Mueve
              </span>
              <span className="block text-[11px] font-semibold text-[#00783A]">
                GAD Municipal de Tena
              </span>
            </div>
            <div className="hidden h-7 w-px bg-[#DFE8E2] sm:block" />
            <img
              src="/tena-escudo.png"
              alt="Escudo del Cantón Tena"
              className="hidden h-8 w-8 object-contain sm:block"
            />
          </a>

          <nav className="hidden items-center gap-7 text-[13.5px] font-semibold text-[#3D5246] lg:flex">
            <a href="#beneficios" className="transition hover:text-[#00783A]">
              Beneficios GAD
            </a>
            <a href="#como-funciona" className="transition hover:text-[#00783A]">
              Cómo funciona
            </a>
            <a href="#aplicaciones" className="transition hover:text-[#00783A]">
              Aplicaciones
            </a>
            <a href="#gobernanza" className="transition hover:text-[#00783A]">
              Gobernanza
            </a>
            <a href="#descargas" className="transition hover:text-[#00783A]">
              Descargas
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href="#descargas"
              className="hidden rounded-[10px] border border-[#CFE0D6] px-4 py-2.5 text-[13px] font-bold text-[#005A2B] transition hover:border-[#00783A] hover:bg-[#F5F9F6] sm:inline-flex"
            >
              Descargar Apps
            </a>
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex items-center gap-1.5 rounded-[10px] bg-[#00783A] px-4 py-2.5 text-[13px] font-bold text-white transition hover:bg-[#005A2B]"
            >
              {isAdmin ? 'Ir al Panel' : 'Consola GAD'}
            </Link>
            <button
              type="button"
              aria-label="Abrir menú de navegación"
              onClick={() => setMobileMenuOpen((v) => !v)}
              className="inline-flex h-10 w-10 items-center justify-center rounded-[10px] border border-[#DFE8E2] text-[#102418] transition hover:bg-[#F5F9F6] lg:hidden"
            >
              {mobileMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>

        {/* Menú móvil desplegable */}
        {mobileMenuOpen && (
          <div className="border-t border-[#E2EBE5] bg-white px-5 py-4 lg:hidden">
            <nav className="flex flex-col gap-1 text-sm font-semibold text-[#2E4237]">
              {[
                ['#beneficios', 'Beneficios GAD'],
                ['#como-funciona', 'Cómo funciona'],
                ['#aplicaciones', 'Aplicaciones'],
                ['#gobernanza', 'Gobernanza'],
                ['#descargas', 'Descargas'],
              ].map(([href, label]) => (
                <a
                  key={href}
                  href={href}
                  onClick={() => setMobileMenuOpen(false)}
                  className="rounded-lg px-3 py-2.5 transition hover:bg-[#F5F9F6] hover:text-[#00783A]"
                >
                  {label}
                </a>
              ))}
            </nav>
          </div>
        )}
      </header>

      <main>
        {/* Hero Editorial */}
        <section id="inicio" className="border-b border-[#E2EBE5] bg-white py-14 sm:py-20 lg:py-24">
          <div className="mx-auto grid max-w-[1200px] items-center gap-12 px-5 sm:px-6 lg:grid-cols-12 lg:gap-10">
            <div className="lg:col-span-6">
              <div className="flex items-center gap-3 text-[11.5px] font-extrabold uppercase tracking-[0.14em] text-[#00783A]">
                <span className="h-[3px] w-7 rounded-full bg-[#F2B705]" />
                <span>GAD Municipal de Tena · Movilidad Urbana</span>
              </div>

              <h1 className="mt-5 text-[38px] font-extrabold leading-[1.05] tracking-[-0.035em] text-[#102418] sm:text-[54px]">
                Taxis oficiales de Tena, ahora en tu teléfono.
              </h1>

              <p className="mt-5 max-w-[520px] text-[16px] leading-[1.65] text-[#3D5246]">
                Plataforma digital de despacho y seguridad ciudadana puesta a
                disposición del <strong>GAD Municipal de Tena</strong>. Conecta
                a habitantes y turistas con unidades autorizadas, código PIN de
                abordaje y monitoreo en tiempo real.
              </p>

              <div className="mt-8 flex flex-wrap items-center gap-3">
                <a
                  href={PASSENGER_APK_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-6 py-3.5 text-sm font-bold text-white shadow-[0_10px_24px_-10px_rgba(0,120,58,0.55)] transition hover:bg-[#005A2B]"
                >
                  <Download className="h-4 w-4" />
                  Descargar App Pasajero
                </a>
                <a
                  href={DRIVER_APK_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#FFF6D6] px-6 py-3.5 text-sm font-bold text-[#102418] ring-1 ring-[#F2B705]/70 transition hover:bg-[#FCEEB7]"
                >
                  <Download className="h-4 w-4 text-[#005A2B]" />
                  App Conductor Taxi
                </a>
              </div>

              <div className="mt-9 grid grid-cols-2 gap-4 border-t border-[#E8EFEA] pt-6 sm:grid-cols-4">
                {[
                  ['100%', 'Taxis autorizados'],
                  ['0%', 'Motos ni informales'],
                  ['4 dígitos', 'PIN de seguridad'],
                  ['5 roles', 'Consola del GAD'],
                ].map(([value, label]) => (
                  <div key={label}>
                    <div className="text-xl font-extrabold tracking-tight tabular-nums text-[#005A2B]">
                      {value}
                    </div>
                    <div className="mt-0.5 text-[12px] font-medium text-[#5A6F63]">
                      {label}
                    </div>
                  </div>
                ))}
              </div>
            </div>

            <div className="lg:col-span-6">
              <div className="relative">
                <div className="overflow-hidden rounded-[24px] border border-[#DFE8E2] bg-[#F6F9F7] shadow-[0_28px_64px_-24px_rgba(0,90,43,0.2)]">
                  <img
                    src="/images/tena-hero-taxi.jpg"
                    alt="Taxi oficial circulando junto al Río Tena en Napo, Ecuador"
                    className="aspect-[4/3] w-full object-cover"
                  />
                  <div className="flex flex-wrap items-center justify-between gap-3 border-t border-[#E2EBE5] bg-white px-5 py-4">
                    <div className="flex items-center gap-3">
                      <img
                        src="/icons/tena-v2/conductores/inicio.svg"
                        alt=""
                        className="h-9 w-9 object-contain"
                      />
                      <div>
                        <div className="text-[13.5px] font-extrabold text-[#102418]">
                          Cobertura Cantón Tena y Parroquias
                        </div>
                        <div className="text-[12px] text-[#5A6F63]">
                          Centro · Malecón Escénico · Terminal Terrestre · Ikiam
                        </div>
                      </div>
                    </div>
                    <span className="inline-flex items-center gap-1.5 rounded-full bg-[#EBF5EF] px-3 py-1 text-[11.5px] font-bold text-[#005A2B]">
                      <span className="h-2 w-2 rounded-full bg-[#00783A]" />
                      Servicio 24/7
                    </span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Beneficios directos para el GAD Municipal de Tena */}
        <section id="beneficios" className="border-b border-[#E2EBE5] bg-[#F6F9F7] py-20 lg:py-24">
          <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
            <div className="max-w-[680px]">
              <div className="flex items-center gap-3 text-[11.5px] font-extrabold uppercase tracking-[0.14em] text-[#00783A]">
                <span className="h-[3px] w-7 rounded-full bg-[#F2B705]" />
                <span>Valor Institucional</span>
              </div>
              <h2 className="mt-3 text-3xl font-extrabold leading-[1.12] tracking-[-0.03em] text-[#102418] sm:text-[40px]">
                Beneficios directos para el GAD Municipal de Tena
              </h2>
              <p className="mt-3.5 text-[15.5px] leading-relaxed text-[#3D5246]">
                Una infraestructura tecnológica propia, sin condiciones
                impuestas, diseñada para proteger al ciudadano, respaldar a las
                cooperativas legales y entregar datos útiles al municipio.
              </p>
            </div>

            <div className="mt-12 grid gap-8 lg:grid-cols-12 lg:items-start">
              {/* Tarjeta destacada institucional con foto panorámica */}
              <div className="overflow-hidden rounded-[22px] border border-[#DFE8E2] bg-white shadow-[0_18px_44px_-24px_rgba(0,90,43,0.16)] lg:col-span-5">
                <img
                  src="/images/tena-amazon-bridge.jpg"
                  alt="Panorámica de la ciudad de Tena y el Río Tena, Napo"
                  className="h-[240px] w-full object-cover"
                />
                <div className="p-6 sm:p-7">
                  <div className="inline-flex items-center gap-2 rounded-lg bg-[#FFF6D6] px-3 py-1 text-[11.5px] font-extrabold text-[#005A2B]">
                    A disposición del Municipio
                  </div>
                  <h3 className="mt-4 text-[20px] font-extrabold leading-snug tracking-tight text-[#102418]">
                    Sin comisiones fijas ni esquemas rígidos
                  </h3>
                  <p className="mt-2.5 text-sm leading-relaxed text-[#3D5246]">
                    En esta etapa no se establecen porcentajes de comisión
                    obligatorios. Las reglas de operación, tarifas referenciales
                    y condiciones de uso quedan a entera disposición del GAD
                    Municipal de Tena y sus cooperativas autorizadas.
                  </p>
                  <div className="mt-6 flex items-center justify-between border-t border-[#E8EFEA] pt-5">
                    <div className="flex items-center gap-2.5">
                      <img
                        src="/tena-escudo.png"
                        alt="Escudo del Cantón Tena"
                        className="h-8 w-8 object-contain"
                      />
                      <span className="text-xs font-bold text-[#102418]">
                        Alcaldía de la DIGNIDAD
                      </span>
                    </div>
                    <Link
                      href="/login"
                      className="inline-flex items-center gap-1 text-xs font-extrabold text-[#00783A] transition hover:text-[#005A2B]"
                    >
                      Abrir Consola
                      <ArrowRight className="h-3.5 w-3.5" />
                    </Link>
                  </div>
                </div>
              </div>

              {/* Lista estructurada de 4 beneficios clave */}
              <div className="grid gap-4 sm:grid-cols-2 lg:col-span-7">
                {MUNICIPAL_BENEFITS.map((item) => (
                  <div
                    key={item.title}
                    className="flex flex-col rounded-2xl border border-[#DFE8E2] bg-white p-6 transition hover:border-[#00783A]/40 hover:shadow-[0_14px_32px_-20px_rgba(0,90,43,0.22)]"
                  >
                    <div className="mb-4 flex h-12 w-12 items-center justify-center rounded-xl bg-[#F6F9F7] p-2.5 ring-1 ring-[#E2EBE5]">
                      <img
                        src={item.icon}
                        alt=""
                        className="h-full w-full object-contain"
                      />
                    </div>
                    <h3 className="text-[16px] font-extrabold tracking-tight text-[#102418]">
                      {item.title}
                    </h3>
                    <p className="mt-2 text-sm leading-relaxed text-[#44594D]">
                      {item.desc}
                    </p>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </section>

        {/* Cómo funciona en 4 pasos */}
        <section id="como-funciona" className="border-b border-[#E2EBE5] bg-white py-20 lg:py-24">
          <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
            <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
              <div className="max-w-[600px]">
                <div className="flex items-center gap-3 text-[11.5px] font-extrabold uppercase tracking-[0.14em] text-[#00783A]">
                  <span className="h-[3px] w-7 rounded-full bg-[#F2B705]" />
                  <span>Flujo de Viaje Verificado</span>
                </div>
                <h2 className="mt-3 text-3xl font-extrabold leading-[1.12] tracking-[-0.03em] text-[#102418] sm:text-[40px]">
                  Cómo funciona un viaje en Tena Se Mueve
                </h2>
              </div>
              <p className="max-w-[380px] text-sm leading-relaxed text-[#44594D]">
                Desde que el ciudadano solicita el taxi hasta la llegada a su
                destino, cada etapa queda protegida y registrada.
              </p>
            </div>

            <div className="mt-12 grid gap-6 sm:grid-cols-2 lg:grid-cols-4">
              {JOURNEY_STEPS.map((item) => (
                <div
                  key={item.step}
                  className="relative flex flex-col rounded-2xl border border-[#E2EBE5] bg-[#FAFDFB] p-6"
                >
                  <div className="flex items-center justify-between">
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white p-2 ring-1 ring-[#DFE8E2]">
                      <img
                        src={item.icon}
                        alt=""
                        className="h-full w-full object-contain"
                      />
                    </div>
                    <span className="text-xs font-extrabold tracking-widest text-[#00783A]">
                      PASO {item.step}
                    </span>
                  </div>
                  <h3 className="mt-5 text-[16px] font-extrabold tracking-tight text-[#102418]">
                    {item.title}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-[#44594D]">
                    {item.desc}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* Visor Interactivo de Aplicaciones Android */}
        <section id="aplicaciones" className="border-b border-[#E2EBE5] bg-[#F6F9F7] py-20 lg:py-24">
          <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
            <div className="grid items-center gap-12 lg:grid-cols-12">
              <div className="lg:col-span-7">
                <div className="flex items-center gap-3 text-[11.5px] font-extrabold uppercase tracking-[0.14em] text-[#00783A]">
                  <span className="h-[3px] w-7 rounded-full bg-[#F2B705]" />
                  <span>Aplicaciones Android Nativas</span>
                </div>
                <h2 className="mt-3 text-3xl font-extrabold leading-[1.12] tracking-[-0.03em] text-[#102418] sm:text-[40px]">
                  Diseñadas para la ciudadanía y el taxismo de Tena
                </h2>
                <p className="mt-3.5 max-w-[560px] text-[15.5px] leading-relaxed text-[#3D5246]">
                  Identidad visual verde esmeralda y amarillo municipal, íconos
                  ilustrados propios y barra de navegación siempre visible.
                </p>

                {/* Selector Pasajero / Conductor */}
                <div className="mt-7 inline-flex rounded-xl border border-[#DCE6E0] bg-white p-1 shadow-xs">
                  {(['passenger', 'driver'] as const).map((mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => setPhoneMode(mode)}
                      className={`rounded-lg px-5 py-2.5 text-[13px] font-bold transition ${
                        phoneMode === mode
                          ? 'bg-[#00783A] text-white shadow-xs'
                          : 'text-[#3D5246] hover:text-[#102418]'
                      }`}
                    >
                      {PHONE_MODES[mode].label}
                    </button>
                  ))}
                </div>

                <div className="mt-7 divide-y divide-[#DCE6E0] border-y border-[#DCE6E0]">
                  {currentPhone.features.map((f) => (
                    <div key={f.title} className="flex gap-3.5 py-5">
                      <CheckCircle2 className="mt-0.5 h-5 w-5 shrink-0 text-[#00783A]" />
                      <div>
                        <h3 className="text-[15.5px] font-extrabold tracking-tight text-[#102418]">
                          {f.title}
                        </h3>
                        <p className="mt-1 text-sm leading-relaxed text-[#44594D]">
                          {f.desc}
                        </p>
                      </div>
                    </div>
                  ))}
                </div>

                <div className="mt-7">
                  <a
                    href={currentPhone.apkUrl}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-6 py-3.5 text-sm font-bold text-white transition hover:bg-[#005A2B]"
                  >
                    <Download className="h-4 w-4" />
                    {currentPhone.apkCta}
                  </a>
                </div>
              </div>

              {/* Vista previa realista de la app con barra inferior fija */}
              <div className="flex justify-center lg:col-span-5">
                <div className="w-[322px] rounded-[40px] bg-[#0B2E1B] p-3 shadow-[0_32px_70px_-24px_rgba(0,90,43,0.38)]">
                  <div className="flex min-h-[560px] flex-col overflow-hidden rounded-[30px] bg-[#F5F8F6]">
                    {phoneMode === 'passenger' ? (
                      <>
                        <div className="bg-[#00783A] px-4 pb-4 pt-4 text-white">
                          <div className="mb-2.5 flex justify-between text-[11px] text-white/80">
                            <span>9:41</span>
                            <span>Tena · GPS Activo</span>
                          </div>
                          <div className="text-[10.5px] font-extrabold tracking-wider text-[#F2B705]">
                            TAXI OFICIAL EN CAMINO
                          </div>
                          <div className="mt-0.5 text-[18px] font-extrabold">
                            Llega en 3 minutos
                          </div>
                        </div>

                        <div className="flex flex-1 flex-col gap-3 p-4">
                          <div className="flex items-center justify-between rounded-xl bg-[#005A2B] px-3.5 py-3 text-white">
                            <div>
                              <div className="text-[10px] font-bold text-white/80">
                                PIN DE SEGURIDAD
                              </div>
                              <div className="text-[11px] text-[#F2B705]">
                                Compártelo al abordar
                              </div>
                            </div>
                            <div className="flex gap-1 tabular-nums">
                              {['4', '8', '2', '9'].map((d) => (
                                <span
                                  key={d}
                                  className="flex h-7 w-6 items-center justify-center rounded-md bg-[#F2B705] text-sm font-extrabold text-[#102418]"
                                >
                                  {d}
                                </span>
                              ))}
                            </div>
                          </div>

                          <div className="rounded-xl border border-[#DFE8E2] bg-white p-3.5">
                            <div className="flex items-center justify-between">
                              <div>
                                <div className="text-sm font-extrabold text-[#102418]">
                                  Carlos Andi · 9.9 / 10
                                </div>
                                <div className="text-[11.5px] text-[#5A6F63]">
                                  Coop. Taxis Tena · Kia Rio
                                </div>
                              </div>
                              <span className="rounded-md bg-[#F2B705] px-2 py-1 text-[11px] font-extrabold tabular-nums text-[#102418]">
                                NAA-4821
                              </span>
                            </div>
                          </div>

                          <div className="flex items-center justify-between rounded-xl border border-[#DFE8E2] bg-white p-3.5">
                            <div>
                              <div className="text-[11px] text-[#5A6F63]">
                                Destino
                              </div>
                              <div className="text-[13px] font-bold text-[#102418]">
                                Malecón Escénico de Tena
                              </div>
                            </div>
                            <div className="text-lg font-extrabold tabular-nums text-[#00783A]">
                              $1.75
                            </div>
                          </div>

                          <div className="mt-auto grid grid-cols-2 gap-2">
                            <div className="rounded-xl border border-[#DFE8E2] bg-white py-2.5 text-center text-xs font-bold text-[#102418]">
                              Chat en vivo
                            </div>
                            <div className="rounded-xl bg-[#FCEEEE] py-2.5 text-center text-xs font-extrabold text-[#B3261E]">
                              Botón SOS
                            </div>
                          </div>
                        </div>

                        {/* Barra inferior fija de Pasajero */}
                        <div className="grid grid-cols-4 border-t border-[#DFE8E2] bg-white px-2 py-2.5 text-center">
                          {[
                            ['Inicio', '/icons/tena-v2/pasajeros/inicio.svg', true],
                            ['Servicios', '/icons/tena-v2/pasajeros/opciones.svg', false],
                            ['Viajes', '/icons/tena-v2/pasajeros/actividad.svg', false],
                            ['Perfil', '/icons/tena-v2/pasajeros/cuenta.svg', false],
                          ].map(([lbl, src, active]) => (
                            <div key={String(lbl)} className="flex flex-col items-center gap-0.5">
                              <img
                                src={String(src)}
                                alt=""
                                className="h-5 w-5 object-contain"
                              />
                              <span
                                className={`text-[10px] font-bold ${
                                  active ? 'text-[#00783A]' : 'text-[#6B7F73]'
                                }`}
                              >
                                {String(lbl)}
                              </span>
                            </div>
                          ))}
                        </div>
                      </>
                    ) : (
                      <>
                        <div className="bg-[#00783A] px-4 pb-4 pt-4 text-white">
                          <div className="mb-2.5 flex justify-between text-[11px] text-white/80">
                            <span>9:41</span>
                            <span>En Servicio · Tena</span>
                          </div>
                          <div className="text-[10.5px] font-extrabold tracking-wider text-[#F2B705]">
                            CONECTADO · RECIBIENDO CARRERAS
                          </div>
                          <div className="mt-0.5 text-[18px] font-extrabold">
                            Tena Se Mueve Conductor
                          </div>
                        </div>

                        <div className="flex flex-1 flex-col gap-3 p-4">
                          <div className="grid grid-cols-2 gap-2.5">
                            <div className="rounded-xl border border-[#C7E5D4] bg-[#EBF5EF] p-3.5">
                              <div className="text-[10.5px] font-bold text-[#005A2B]">
                                HOY
                              </div>
                              <div className="mt-1 text-xl font-extrabold tabular-nums text-[#102418]">
                                $38.40
                              </div>
                            </div>
                            <div className="rounded-xl border border-[#DFE8E2] bg-white p-3.5">
                              <div className="text-[10.5px] font-bold text-[#5A6F63]">
                                CARRERAS
                              </div>
                              <div className="mt-1 text-xl font-extrabold tabular-nums text-[#102418]">
                                14
                              </div>
                            </div>
                          </div>

                          <div className="rounded-xl border border-[#DFE8E2] bg-white p-3.5">
                            <div className="text-[10.5px] font-extrabold text-[#00783A]">
                              NUEVA SOLICITUD · 450 M
                            </div>
                            <div className="mt-1 text-sm font-extrabold text-[#102418]">
                              Parque Central → Terminal Terrestre
                            </div>
                            <div className="mt-0.5 text-xs tabular-nums text-[#5A6F63]">
                              3.2 km · Efectivo · $2.40
                            </div>
                            <div className="mt-3 rounded-xl bg-[#00783A] py-2.5 text-center text-xs font-extrabold text-[#F2B705]">
                              Aceptar carrera
                            </div>
                          </div>

                          <div className="mt-auto flex items-center justify-between rounded-xl border border-[#DFE8E2] bg-white p-3.5">
                            <span className="text-xs font-bold text-[#102418]">
                              Estado de unidad
                            </span>
                            <span className="rounded-full bg-[#EBF5EF] px-2.5 py-0.5 text-xs font-extrabold text-[#005A2B]">
                              Habilitado
                            </span>
                          </div>
                        </div>

                        {/* Barra inferior fija de Conductor */}
                        <div className="grid grid-cols-3 border-t border-[#DFE8E2] bg-white px-2 py-2.5 text-center">
                          {[
                            ['Inicio', '/icons/tena-v2/conductores/inicio.svg', true],
                            ['Ganancias', '/icons/tena-v2/conductores/ganancias.svg', false],
                            ['Perfil', '/icons/tena-v2/conductores/cuenta.svg', false],
                          ].map(([lbl, src, active]) => (
                            <div key={String(lbl)} className="flex flex-col items-center gap-0.5">
                              <img
                                src={String(src)}
                                alt=""
                                className="h-5 w-5 object-contain"
                              />
                              <span
                                className={`text-[10px] font-bold ${
                                  active ? 'text-[#00783A]' : 'text-[#6B7F73]'
                                }`}
                              >
                                {String(lbl)}
                              </span>
                            </div>
                          ))}
                        </div>
                      </>
                    )}
                  </div>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Gobernanza Municipal Interactivo (5 Roles Aislados) */}
        <section id="gobernanza" className="border-b border-[#E2EBE5] bg-white py-20 lg:py-24">
          <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
            <div className="grid items-center gap-12 lg:grid-cols-12">
              <div className="lg:col-span-5">
                <div className="overflow-hidden rounded-[22px] border border-[#DFE8E2] bg-[#F6F9F7] shadow-[0_22px_50px_-24px_rgba(0,90,43,0.22)]">
                  <img
                    src="/images/tena-verified-driver.jpg"
                    alt="Conductor profesional de taxi oficial verificado en Tena"
                    className="h-[380px] w-full object-cover sm:h-[430px]"
                  />
                  <div className="flex items-center gap-3 border-t border-[#DFE8E2] bg-white px-5 py-4">
                    <ShieldCheck className="h-5 w-5 shrink-0 text-[#00783A]" />
                    <p className="text-xs font-semibold leading-snug text-[#2E4237]">
                      Cada área municipal opera con credenciales propias y
                      aislamiento estricto de permisos.
                    </p>
                  </div>
                </div>
              </div>

              <div className="lg:col-span-7">
                <div className="flex items-center gap-3 text-[11.5px] font-extrabold uppercase tracking-[0.14em] text-[#00783A]">
                  <span className="h-[3px] w-7 rounded-full bg-[#F2B705]" />
                  <span>Gobernanza y Seguridad</span>
                </div>
                <h2 className="mt-3 text-3xl font-extrabold leading-[1.12] tracking-[-0.03em] text-[#102418] sm:text-[40px]">
                  Consola GAD con 5 roles independientes
                </h2>
                <p className="mt-3.5 text-[15.5px] leading-relaxed text-[#3D5246]">
                  Cada departamento del municipio ve únicamente su módulo de
                  trabajo, con registro de auditoría legible en español y sin
                  mezclar responsabilidades.
                </p>

                {/* Pestañas de roles */}
                <div className="mt-7 flex flex-wrap gap-2">
                  {GAD_ROLES.map((role) => {
                    const isSelected = role.id === activeRole.id
                    return (
                      <button
                        key={role.id}
                        type="button"
                        onClick={() => setActiveRoleId(role.id)}
                        className={`rounded-xl px-4 py-2 text-xs font-bold transition ${
                          isSelected
                            ? 'bg-[#00783A] text-white shadow-xs'
                            : 'border border-[#DCE6E0] bg-[#FAFDFB] text-[#3D5246] hover:border-[#00783A]/40 hover:text-[#102418]'
                        }`}
                      >
                        {role.name}
                      </button>
                    )
                  })}
                </div>

                {/* Detalle del rol activo */}
                <div className="mt-5 rounded-2xl border border-[#DFE8E2] bg-[#F6F9F7] p-6">
                  <div className="flex flex-wrap items-center justify-between gap-2">
                    <h3 className="text-lg font-extrabold text-[#102418]">
                      {activeRole.name}
                    </h3>
                    <span className="rounded-lg bg-[#FFF6D6] px-3 py-1 text-[11.5px] font-extrabold text-[#005A2B]">
                      {activeRole.tag}
                    </span>
                  </div>
                  <p className="mt-2.5 text-sm leading-relaxed text-[#3D5246]">
                    {activeRole.summary}
                  </p>
                  <ul className="mt-4 space-y-2.5 border-t border-[#DCE6E0] pt-4">
                    {activeRole.permissions.map((perm) => (
                      <li
                        key={perm}
                        className="flex items-start gap-2.5 text-sm font-medium text-[#1F3428]"
                      >
                        <CheckCircle2 className="mt-0.5 h-4 w-4 shrink-0 text-[#00783A]" />
                        <span>{perm}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Banda Final de Descargas y Revisión Institucional */}
        <section id="descargas" className="bg-[#EBF5EF] py-16 lg:py-20">
          <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
            <div className="flex flex-col items-start justify-between gap-8 rounded-[24px] border border-[#CFE2D7] bg-white p-8 shadow-[0_18px_48px_-24px_rgba(0,90,43,0.18)] lg:flex-row lg:items-center lg:p-11">
              <div className="max-w-[600px]">
                <div className="flex items-center gap-3">
                  <img
                    src="/tena-se-mueve-mark.png"
                    alt="Logo Tena Se Mueve"
                    className="h-10 w-10 object-contain"
                  />
                  <img
                    src="/tena-escudo.png"
                    alt="Escudo del Cantón Tena"
                    className="h-9 w-9 object-contain"
                  />
                  <span className="text-xs font-extrabold uppercase tracking-[0.12em] text-[#00783A]">
                    Listo para evaluación municipal
                  </span>
                </div>
                <h2 className="mt-4 text-2xl font-extrabold leading-tight tracking-[-0.025em] text-[#102418] sm:text-3xl">
                  Prueba hoy mismo las aplicaciones y la Consola GAD
                </h2>
                <p className="mt-2.5 text-sm leading-relaxed text-[#44594D]">
                  Descarga los instaladores oficiales para Android (Pasajero y
                  Conductor) o ingresa directamente al panel administrativo para
                  revisar el funcionamiento en vivo.
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-3">
                <a
                  href={PASSENGER_APK_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-5 py-3.5 text-sm font-bold text-white transition hover:bg-[#005A2B]"
                >
                  <Download className="h-4 w-4" />
                  APK Pasajero
                </a>
                <a
                  href={DRIVER_APK_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#FFF6D6] px-5 py-3.5 text-sm font-bold text-[#102418] ring-1 ring-[#F2B705]/70 transition hover:bg-[#FCEEB7]"
                >
                  <Download className="h-4 w-4 text-[#005A2B]" />
                  APK Conductor
                </a>
                <Link
                  href={isAdmin ? '/dashboard' : '/login'}
                  className="inline-flex items-center gap-1.5 rounded-xl border border-[#CFE0D6] bg-white px-5 py-3.5 text-sm font-bold text-[#005A2B] transition hover:bg-[#F6F9F7]"
                >
                  {isAdmin ? 'Ir al Panel' : 'Consola GAD'}
                  <ArrowRight className="h-4 w-4" />
                </Link>
              </div>
            </div>
          </div>
        </section>
      </main>

      {/* Pie de Página Institucional */}
      <footer className="border-t border-[#DFE8E2] bg-white py-14 text-[13px] text-[#44594D]">
        <div className="mx-auto max-w-[1200px] px-5 sm:px-6">
          <div className="grid gap-9 border-b border-[#E8EFEA] pb-10 sm:grid-cols-2 lg:grid-cols-4">
            <div>
              <div className="flex items-center gap-3">
                <img
                  src="/tena-escudo.png"
                  alt="Escudo del Cantón Tena"
                  className="h-10 w-10 object-contain"
                />
                <div>
                  <div className="text-sm font-extrabold text-[#102418]">
                    Tena Se Mueve · GAD Tena
                  </div>
                  <div className="text-[11px] font-semibold text-[#00783A]">
                    Alcaldía de la DIGNIDAD
                  </div>
                </div>
              </div>
              <p className="mt-3.5 leading-relaxed text-[#5A6F63]">
                Plataforma de movilidad urbana, seguridad ciudadana y despacho
                exclusivo para taxis autorizados del cantón Tena.
              </p>
            </div>

            <div>
              <div className="mb-3 font-bold text-[#102418]">Aplicaciones</div>
              <div className="grid gap-2">
                <a href={PASSENGER_APK_URL} className="transition hover:text-[#00783A]">
                  App Pasajero (Android APK)
                </a>
                <a href={DRIVER_APK_URL} className="transition hover:text-[#00783A]">
                  App Conductor Taxi (Android APK)
                </a>
              </div>
            </div>

            <div>
              <div className="mb-3 font-bold text-[#102418]">Institucional</div>
              <div className="grid gap-2">
                <Link href="/login" className="transition hover:text-[#00783A]">
                  Consola GAD (5 Roles)
                </Link>
                <a href="#beneficios" className="transition hover:text-[#00783A]">
                  Beneficios Municipales
                </a>
                <a href="#gobernanza" className="transition hover:text-[#00783A]">
                  Gobernanza y Seguridad
                </a>
              </div>
            </div>

            <div>
              <div className="mb-3 font-bold text-[#102418]">Cobertura</div>
              <div className="grid gap-2 text-[#5A6F63]">
                <span>Tena Urbano y Parroquias</span>
                <span>Terminal Terrestre · Malecón</span>
                <span>Universidad Ikiam · Archidona</span>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-6 text-xs text-[#6B7F73]">
            <span>© 2026 Tena Se Mueve · Propuesta Institucional GAD Municipal de Tena</span>
            <span>Cumplimiento LOPDP · Infraestructura en nube segura</span>
          </div>
        </div>
      </footer>
    </div>
  )
}
