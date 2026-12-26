'use client'

import { useState } from 'react'
import Link from 'next/link'
import {
  ArrowRight,
  CarFront,
  CheckCircle2,
  ChevronDown,
  Download,
  Lock,
  MapPin,
  ShieldCheck,
  Smartphone,
  Star,
  Wallet,
} from 'lucide-react'

const PASSENGER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-passenger.apk'
const DRIVER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-driver.apk'

const TENA_ROUTES = [
  {
    id: 'malecon',
    label: 'Parque Central → Malecón Escénico',
    km: 1.8,
    min: 5,
    fare: 1.75,
  },
  {
    id: 'terminal',
    label: 'Centro de Tena → Terminal Terrestre',
    km: 3.2,
    min: 8,
    fare: 2.4,
  },
  {
    id: 'hospital',
    label: 'Barrio Aeropuerto → Hospital José María Velasco Ibarra',
    km: 2.6,
    min: 7,
    fare: 2.1,
  },
  {
    id: 'ikiam',
    label: 'Parque Lineal → Universidad Regional Amazónica Ikiam',
    km: 7.4,
    min: 14,
    fare: 4.5,
  },
]

const FAQS = [
  {
    q: '¿Qué vehículos operan en Jagoo Ride · Tena?',
    a: 'Exclusivamente Taxis Oficiales autorizados y verificados en el cantón Tena (cédula, licencia profesional, matrícula y registro de cooperativa validados desde la Consola Municipal).',
  },
  {
    q: '¿Para qué sirve el código PIN de 4 dígitos?',
    a: 'Antes de iniciar cada carrera, el conductor debe ingresar el PIN de 4 dígitos que aparece en tu teléfono. Así confirmas que abordas el taxi oficial asignado.',
  },
  {
    q: '¿Cómo funcionan los pagos, recargas y retiros?',
    a: 'Puedes pagar en efectivo o con tu Billetera recargada por transferencia bancaria (aprobada por Tesorería con comprobante). Los conductores retiran sus ganancias a su cuenta bancaria desde $5.00.',
  },
  {
    q: '¿Cómo me registro como conductor de taxi?',
    a: 'Descarga la app Jagoo Conductor Tena, sube tu cédula, licencia profesional y foto de tu unidad. El equipo de Control de Movilidad valida tus documentos y activa tu cuenta.',
  },
  {
    q: '¿Cómo funciona la publicidad local dentro de la app?',
    a: 'Los comercios de Tena y comunicados del GAD Municipal se gestionan desde el módulo de Publicidad del panel web y se actualizan en vivo sin necesidad de reinstalar la aplicación.',
  },
]

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [selectedRouteId, setSelectedRouteId] = useState<string>(TENA_ROUTES[0].id)
  const [tripsPerDay, setTripsPerDay] = useState<number>(16)
  const [openFaq, setOpenFaq] = useState<number>(0)

  const activeRoute =
    TENA_ROUTES.find((r) => r.id === selectedRouteId) ?? TENA_ROUTES[0]
  const avgFare = 2.6
  const weeklyNet = Math.round(tripsPerDay * avgFare * 6 * 0.88) // 12% comisión ref.

  return (
    <div className="min-h-screen bg-[#F7F7F7] text-[#1C1B1F] selection:bg-[#FFD000] selection:text-[#181B2A]">
      {/* ── Barra Institucional Superior ── */}
      <header className="sticky top-0 z-40 border-b border-white/10 bg-[#181B2A]/95 text-white backdrop-blur-md">
        <div className="mx-auto flex h-[74px] max-w-6xl items-center justify-between gap-4 px-5 sm:px-6">
          <a href="#inicio" className="flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#181B2A] p-1 ring-2 ring-[#FFD000]/70">
              <img
                src="/tena-escudo.png"
                alt="GAD Municipal de Tena"
                className="h-full w-full object-contain"
              />
            </div>
            <div className="leading-tight">
              <span className="block text-[17px] font-extrabold tracking-tight text-white">
                Jagoo Ride · Tena
              </span>
              <span className="block text-[11px] font-semibold text-[#FFD000]">
                GAD Municipal de Tena · Taxis Oficiales
              </span>
            </div>
          </a>

          <nav className="hidden items-center gap-7 text-sm font-medium text-white/80 md:flex">
            <a href="#inicio" className="transition hover:text-[#FFD000]">
              Inicio
            </a>
            <a href="#tarifas" className="transition hover:text-[#FFD000]">
              Tarifas
            </a>
            <a href="#seguridad" className="transition hover:text-[#FFD000]">
              Seguridad
            </a>
            <a href="#conductores" className="transition hover:text-[#FFD000]">
              Conductores
            </a>
            <a href="#ayuda" className="transition hover:text-[#FFD000]">
              Preguntas
            </a>
          </nav>

          <div className="flex items-center gap-2.5">
            <a
              href={PASSENGER_APK_URL}
              className="hidden items-center gap-1.5 rounded-xl bg-[#FFD000] px-4 py-2 text-xs font-bold text-[#181B2A] transition hover:bg-[#FCB900] sm:inline-flex"
            >
              <Download className="h-3.5 w-3.5" />
              Descargar App
            </a>
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex items-center gap-1.5 rounded-xl border border-white/20 bg-white/5 px-3.5 py-2 text-xs font-semibold text-white transition hover:bg-white/10"
            >
              <Lock className="h-3.5 w-3.5 text-[#FFD000]" />
              {isAdmin ? 'Ir al Panel' : 'Consola GAD'}
            </Link>
          </div>
        </div>
      </header>

      {/* ── HERO EDITORIAL CON FOTOGRAFÍA DE TENA ── */}
      <section
        id="inicio"
        className="relative overflow-hidden bg-[#181B2A] text-white"
      >
        <div className="absolute inset-0">
          <img
            src="/images/tena-hero-taxi.jpg"
            alt="Taxi oficial recorriendo el malecón de Tena, Napo"
            className="h-full w-full object-cover opacity-35"
          />
          <div className="absolute inset-0 bg-gradient-to-r from-[#181B2A] via-[#181B2A]/88 to-[#181B2A]/45" />
        </div>

        <div className="relative mx-auto grid max-w-6xl gap-10 px-5 py-16 sm:px-6 lg:grid-cols-12 lg:items-center lg:py-24">
          <div className="lg:col-span-7 space-y-6">
            <div className="inline-flex items-center gap-2 rounded-full border border-[#FFD000]/35 bg-[#FFD000]/10 px-3.5 py-1.5 text-xs font-bold tracking-wide text-[#FFD000]">
              <ShieldCheck className="h-4 w-4 text-[#00D084]" />
              MOVILIDAD SEGURA · CANTÓN TENA, NAPO
            </div>

            <h1 className="text-4xl font-extrabold leading-[1.08] tracking-tight text-white sm:text-5xl">
              Taxis oficiales de Tena,{' '}
              <span className="text-[#FFD000]">seguros y verificados</span> en tu
              teléfono.
            </h1>

            <p className="max-w-xl text-base leading-relaxed text-white/80 sm:text-lg">
              Pide un taxi autorizado con tarifa transparente, seguimiento GPS en
              tiempo real, verificación con código PIN de 4 dígitos y respaldo
              institucional para ciudadanos y turistas en la Capital de la
              Guayusa y la Canela.
            </p>

            {/* Botones de descarga directa de APKs */}
            <div className="flex flex-wrap gap-3 pt-2">
              <a
                href={PASSENGER_APK_URL}
                className="inline-flex items-center gap-2.5 rounded-xl bg-[#FFD000] px-6 py-3.5 text-sm font-extrabold text-[#181B2A] shadow-lg transition hover:bg-[#FCB900]"
              >
                <Download className="h-4 w-4" />
                Descargar App Pasajero (APK)
              </a>
              <a
                href={DRIVER_APK_URL}
                className="inline-flex items-center gap-2.5 rounded-xl border border-white/25 bg-white/10 px-6 py-3.5 text-sm font-bold text-white backdrop-blur-sm transition hover:bg-white/15"
              >
                <CarFront className="h-4 w-4 text-[#00D084]" />
                App Conductor Taxi (APK)
              </a>
            </div>

            {/* Indicadores institucionales */}
            <div className="grid grid-cols-3 gap-4 border-t border-white/15 pt-6 text-left">
              <div>
                <p className="text-2xl font-extrabold tabular-nums text-[#FFD000]">
                  100%
                </p>
                <p className="text-xs text-white/70">
                  Taxis oficiales verificados
                </p>
              </div>
              <div>
                <p className="text-2xl font-extrabold tabular-nums text-[#00D084]">
                  PIN 4D
                </p>
                <p className="text-xs text-white/70">
                  Validación obligatoria al abordar
                </p>
              </div>
              <div>
                <p className="text-2xl font-extrabold tabular-nums text-white">
                  24/7
                </p>
                <p className="text-xs text-white/70">
                  Monitoreo en Consola Municipal
                </p>
              </div>
            </div>
          </div>

          {/* Tarjeta Interactiva de Tarifa Referencial en Tena */}
          <div id="tarifas" className="lg:col-span-5">
            <div className="rounded-2xl border border-white/15 bg-white p-6 text-[#1C1B1F] shadow-2xl">
              <div className="flex items-center justify-between border-b border-[#EAEAEA] pb-4">
                <div>
                  <span className="text-[11px] font-bold uppercase tracking-wider text-[#019E2B]">
                    Estimador en vivo · Tena
                  </span>
                  <h2 className="text-lg font-extrabold text-[#181B2A]">
                    Consulta tu carrera en Taxi
                  </h2>
                </div>
                <span className="rounded-lg bg-[#E6F6EC] px-2.5 py-1 text-xs font-bold text-[#016E1E]">
                  Solo Taxi
                </span>
              </div>

              <div className="mt-4 space-y-2.5">
                {TENA_ROUTES.map((route) => {
                  const selected = route.id === activeRoute.id
                  return (
                    <button
                      key={route.id}
                      type="button"
                      onClick={() => setSelectedRouteId(route.id)}
                      className={`flex w-full items-center justify-between rounded-xl border px-3.5 py-3 text-left transition ${
                        selected
                          ? 'border-[#181B2A] bg-[#181B2A] text-white'
                          : 'border-[#EAEAEA] bg-[#F7F7F7] text-[#1C1B1F] hover:border-[#181B2A]/40'
                      }`}
                    >
                      <div className="flex items-center gap-2.5 pr-2">
                        <MapPin
                          className={`h-4 w-4 flex-shrink-0 ${
                            selected ? 'text-[#FFD000]' : 'text-[#019E2B]'
                          }`}
                        />
                        <span className="text-xs font-semibold leading-snug">
                          {route.label}
                        </span>
                      </div>
                      <span
                        className={`text-sm font-extrabold tabular-nums ${
                          selected ? 'text-[#FFD000]' : 'text-[#181B2A]'
                        }`}
                      >
                        ${route.fare.toFixed(2)}
                      </span>
                    </button>
                  )
                })}
              </div>

              <div className="mt-5 flex items-center justify-between rounded-xl bg-[#F7F7F7] p-4 border border-[#EAEAEA]">
                <div>
                  <p className="text-xs font-medium text-[#7A7A7A]">
                    Distancia y tiempo estimado
                  </p>
                  <p className="text-sm font-bold text-[#181B2A] tabular-nums">
                    {activeRoute.km} km · ~{activeRoute.min} min
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-xs font-medium text-[#7A7A7A]">
                    Tarifa oficial aprox.
                  </p>
                  <p className="text-2xl font-extrabold tabular-nums text-[#019E2B]">
                    ${activeRoute.fare.toFixed(2)}
                  </p>
                </div>
              </div>

              <a
                href={PASSENGER_APK_URL}
                className="mt-4 flex w-full items-center justify-center gap-2 rounded-xl bg-[#181B2A] px-4 py-3 text-sm font-bold text-white transition hover:bg-[#242840]"
              >
                Pedir taxi desde la App
                <ArrowRight className="h-4 w-4 text-[#FFD000]" />
              </a>
            </div>
          </div>
        </div>
      </section>

      {/* ── FRANJA INSTITUCIONAL TRICOLOR TENA ── */}
      <div className="flex h-1.5 w-full">
        <div className="w-1/3 bg-[#019E2B]" />
        <div className="w-1/3 bg-[#FFD000]" />
        <div className="w-1/3 bg-[#181B2A]" />
      </div>

      {/* ── CÓMO FUNCIONA (3 PASOS CLAROS) ── */}
      <section className="mx-auto max-w-6xl px-5 py-16 sm:px-6">
        <div className="max-w-2xl">
          <span className="text-xs font-bold uppercase tracking-wider text-[#019E2B]">
            Experiencia simple y auditada
          </span>
          <h2 className="mt-1 text-3xl font-extrabold tracking-tight text-[#181B2A]">
            Movilidad moderna diseñada para la ciudad de Tena
          </h2>
        </div>

        <div className="mt-10 grid gap-6 md:grid-cols-3">
          {[
            {
              step: '01',
              icon: Smartphone,
              title: 'Elige tu destino en el mapa',
              desc: 'Selecciona tu punto de recogida y destino en cualquier barrio de Tena y conoce la tarifa referencial antes de confirmar.',
            },
            {
              step: '02',
              icon: ShieldCheck,
              title: 'Aborda con PIN de seguridad',
              desc: 'Visualiza el nombre, foto, placa y calificación de tu conductor. La carrera solo inicia cuando ingresa tu PIN de 4 dígitos.',
            },
            {
              step: '03',
              icon: Wallet,
              title: 'Paga en efectivo o Billetera',
              desc: 'Liquida al llegar en efectivo o con saldo recargado por transferencia bancaria, con comprobante y trazabilidad total.',
            },
          ].map((item) => {
            const Icon = item.icon
            return (
              <div
                key={item.step}
                className="rounded-2xl border border-[#EAEAEA] bg-white p-6 transition hover:border-[#181B2A]/30"
              >
                <div className="flex items-center justify-between">
                  <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-[#E6F6EC] text-[#019E2B]">
                    <Icon className="h-5 w-5" />
                  </div>
                  <span className="text-xs font-extrabold tracking-widest text-[#7A7A7A]">
                    PASO {item.step}
                  </span>
                </div>
                <h3 className="mt-4 text-lg font-bold text-[#181B2A]">
                  {item.title}
                </h3>
                <p className="mt-2 text-sm leading-relaxed text-[#40505D]">
                  {item.desc}
                </p>
              </div>
            )
          })}
        </div>
      </section>

      {/* ── SEGURIDAD Y CONFIANZA CIUDADANA (CON FOTO REALISTA DE CONDUCTOR) ── */}
      <section id="seguridad" className="border-y border-[#EAEAEA] bg-white py-16">
        <div className="mx-auto grid max-w-6xl gap-10 px-5 sm:px-6 lg:grid-cols-12 lg:items-center">
          <div className="lg:col-span-6">
            <div className="overflow-hidden rounded-2xl border border-[#EAEAEA] shadow-md">
              <img
                src="/images/tena-verified-driver.jpg"
                alt="Conductor oficial verificado de Tena"
                className="h-[360px] w-full object-cover"
              />
            </div>
          </div>

          <div className="lg:col-span-6 space-y-5">
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#E6F6EC] px-3 py-1 text-xs font-bold text-[#016E1E]">
              <ShieldCheck className="h-3.5 w-3.5" />
              Control de Movilidad Municipal
            </span>
            <h2 className="text-3xl font-extrabold tracking-tight text-[#181B2A]">
              Cada conductor y unidad pasa por verificación documental
            </h2>
            <p className="text-sm leading-relaxed text-[#40505D]">
              A diferencia de plataformas informales, en Jagoo Ride · Tena solo
              operan taxistas aprobados manualmente desde el Panel Administrativo
              Municipal con registro de auditoría en tiempo real.
            </p>

            <ul className="space-y-3 pt-1">
              {[
                'Validación de cédula, licencia profesional y matrícula vehicular.',
                'Seguimiento GPS continuo y mapa en vivo en la Consola del GAD.',
                'Centro de Seguridad integrado, chat en vivo y calificación de 10 estrellas.',
                'Roles separados: Dirección, Moderación, Tesorería, Publicidad y Auditoría.',
              ].map((point) => (
                <li
                  key={point}
                  className="flex items-start gap-2.5 text-sm font-medium text-[#1C1B1F]"
                >
                  <CheckCircle2 className="mt-0.5 h-4 w-4 flex-shrink-0 text-[#019E2B]" />
                  <span>{point}</span>
                </li>
              ))}
            </ul>
          </div>
        </div>
      </section>

      {/* ── SECCIÓN CONDUCTORES + FOTO AÉREA DE TENA ── */}
      <section id="conductores" className="mx-auto max-w-6xl px-5 py-16 sm:px-6">
        <div className="overflow-hidden rounded-3xl bg-[#181B2A] text-white shadow-xl">
          <div className="grid lg:grid-cols-12">
            <div className="p-8 sm:p-10 lg:col-span-6 flex flex-col justify-between space-y-6">
              <div className="space-y-4">
                <span className="inline-flex items-center gap-1.5 rounded-full bg-[#FFD000]/15 px-3 py-1 text-xs font-bold text-[#FFD000]">
                  <Star className="h-3.5 w-3.5" />
                  Para Cooperativas y Taxistas de Tena
                </span>
                <h2 className="text-3xl font-extrabold tracking-tight">
                  Recibe más carreras y retira tus ganancias directo a tu banco
                </h2>
                <p className="text-sm leading-relaxed text-white/75">
                  Comisión justa definida por la administración local, retiros
                  transparentes validados por Tesorería con comprobante en tu
                  app y cero competencia de motos informales.
                </p>
              </div>

              <div className="rounded-2xl border border-white/10 bg-white/5 p-5 space-y-3">
                <div className="flex items-center justify-between text-xs font-semibold">
                  <span className="text-white/80">
                    Carreras estimadas por día
                  </span>
                  <span className="rounded-md bg-[#FFD000] px-2.5 py-0.5 font-extrabold text-[#181B2A] tabular-nums">
                    {tripsPerDay} carreras/día
                  </span>
                </div>
                <input
                  type="range"
                  min={6}
                  max={30}
                  value={tripsPerDay}
                  onChange={(e) => setTripsPerDay(Number(e.target.value))}
                  className="w-full accent-[#FFD000]"
                />
                <div className="flex items-end justify-between pt-1">
                  <span className="text-xs text-white/65">
                    Ingreso neto semanal estimado (6 días)
                  </span>
                  <span className="text-3xl font-extrabold tabular-nums text-[#00D084]">
                    ${weeklyNet} USD
                  </span>
                </div>
              </div>

              <div>
                <a
                  href={DRIVER_APK_URL}
                  className="inline-flex items-center gap-2 rounded-xl bg-[#FFD000] px-6 py-3.5 text-sm font-extrabold text-[#181B2A] transition hover:bg-[#FCB900]"
                >
                  <Download className="h-4 w-4" />
                  Descargar Jagoo Conductor Tena (APK)
                </a>
              </div>
            </div>

            <div className="relative min-h-[280px] lg:col-span-6">
              <img
                src="/images/tena-amazon-bridge.jpg"
                alt="Vista panorámica del Río Tena y taxis en la ciudad de Tena, Napo"
                className="h-full w-full object-cover"
              />
              <div className="absolute inset-0 bg-gradient-to-t from-[#181B2A]/80 via-transparent to-transparent lg:bg-gradient-to-r lg:from-[#181B2A] lg:via-transparent" />
              <div className="absolute bottom-5 left-5 right-5 rounded-xl border border-white/15 bg-[#181B2A]/80 p-3.5 backdrop-blur-sm">
                <p className="text-xs font-bold text-[#FFD000]">
                  Tena · Napo, Ecuador
                </p>
                <p className="text-xs text-white/85">
                  Cobertura urbana, parroquias cercanas, Terminal Terrestre,
                  Malecón y Universidad Ikiam.
                </p>
              </div>
            </div>
          </div>
        </div>
      </section>

      {/* ── PREGUNTAS FRECUENTES ── */}
      <section id="ayuda" className="mx-auto max-w-4xl px-5 pb-20 sm:px-6">
        <div className="text-center">
          <span className="text-xs font-bold uppercase tracking-wider text-[#019E2B]">
            Transparencia ciudadana
          </span>
          <h2 className="mt-1 text-3xl font-extrabold tracking-tight text-[#181B2A]">
            Preguntas frecuentes
          </h2>
        </div>

        <div className="mt-8 space-y-3">
          {FAQS.map((faq, idx) => {
            const isOpen = openFaq === idx
            return (
              <div
                key={faq.q}
                className="overflow-hidden rounded-2xl border border-[#EAEAEA] bg-white"
              >
                <button
                  type="button"
                  onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                  className="flex w-full items-center justify-between px-5 py-4 text-left"
                >
                  <span className="text-sm font-bold text-[#181B2A]">
                    {faq.q}
                  </span>
                  <ChevronDown
                    className={`h-4 w-4 flex-shrink-0 text-[#7A7A7A] transition-transform ${
                      isOpen ? 'rotate-180 text-[#181B2A]' : ''
                    }`}
                  />
                </button>
                {isOpen && (
                  <div className="border-t border-[#EAEAEA] px-5 py-4 text-sm leading-relaxed text-[#40505D]">
                    {faq.a}
                  </div>
                )}
              </div>
            )
          })}
        </div>
      </section>

      {/* ── PIE DE PÁGINA INSTITUCIONAL ── */}
      <footer className="border-t border-[#28282B] bg-[#181B2A] text-white">
        <div className="mx-auto flex max-w-6xl flex-col gap-6 px-5 py-10 sm:px-6 md:flex-row md:items-center md:justify-between">
          <div className="flex items-center gap-3.5">
            <img
              src="/tena-escudo.png"
              alt="Escudo del Cantón Tena"
              className="h-12 w-12 object-contain"
            />
            <div>
              <p className="text-sm font-extrabold text-white">
                Jagoo Ride · GAD Municipal de Tena
              </p>
              <p className="text-xs text-[#FFD000]">
                Alcaldía de la DIGNIDAD · Movilidad Segura Exclusiva en Taxis
              </p>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-5 text-xs text-white/70">
            <a href={PASSENGER_APK_URL} className="hover:text-[#FFD000]">
              APK Pasajero
            </a>
            <a href={DRIVER_APK_URL} className="hover:text-[#FFD000]">
              APK Conductor
            </a>
            <Link href="/login" className="hover:text-[#FFD000]">
              Consola Administrativa
            </Link>
            <span>© 2026 Tena, Napo — Ecuador</span>
          </div>
        </div>
      </footer>
    </div>
  )
}
