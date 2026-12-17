'use client'

import { useState } from 'react'
import Link from 'next/link'
import {
  ArrowRight,
  Bike,
  CarFront,
  CheckCircle2,
  ChevronDown,
  Lock,
  MapPin,
  ShieldCheck,
  Smartphone,
  Sparkles,
  Star,
  Wallet,
} from 'lucide-react'

type SectionKey = 'inicio' | 'viaja' | 'conduce' | 'seguridad' | 'ayuda'

const NAV_ITEMS: { key: SectionKey; label: string }[] = [
  { key: 'inicio', label: 'Inicio' },
  { key: 'viaja', label: 'Viaja' },
  { key: 'conduce', label: 'Conduce' },
  { key: 'seguridad', label: 'Seguridad' },
  { key: 'ayuda', label: 'Ayuda' },
]

const FAQS = [
  {
    q: '¿Cómo puedo pagar mis viajes en Jagoo Ride?',
    a: 'Puedes pagar en efectivo directamente al conductor al llegar, o usar tu Billetera Jagoo Ride recargada por transferencia o depósito bancario.',
  },
  {
    q: '¿Para qué sirve el PIN de 4 dígitos al subir?',
    a: 'Es tu llave de seguridad. El viaje no inicia hasta que el conductor ingresa el código de 4 dígitos que aparece en tu pantalla, garantizando que subes al vehículo correcto.',
  },
  {
    q: '¿Cómo funcionan las recargas y retiros de billetera?',
    a: 'Los pasajeros suben su comprobante de transferencia desde la app y el equipo de Jagoo Ride lo acredita al instante. Los conductores retiran sus ganancias directo a su cuenta bancaria desde $5.00.',
  },
  {
    q: '¿Cómo funciona la calificación de 10 estrellas?',
    a: 'Tanto pasajeros como conductores inician con 10.0 / 10 estrellas. Al finalizar cada viaje ambos se califican mutuamente para mantener una comunidad respetuosa y segura.',
  },
  {
    q: '¿Cuánto tarda mi aprobación como conductor?',
    a: 'Una vez que subes tu cédula, licencia y matrícula desde la app Jagoo Conductor, nuestro equipo valida tus documentos en el panel administrativo y te notifica cuando tu cuenta queda activa.',
  },
]

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [activeTab, setActiveTab] = useState<SectionKey>('inicio')
  const [heroVehicle, setHeroVehicle] = useState<'taxi' | 'moto'>('taxi')
  const [calcVehicle, setCalcVehicle] = useState<'taxi' | 'moto'>('taxi')
  const [tripsPerDay, setTripsPerDay] = useState<number>(14)
  const [openFaq, setOpenFaq] = useState<number>(0)

  const heroFare = heroVehicle === 'taxi' ? 2.58 : 1.72
  const heroEta =
    heroVehicle === 'taxi' ? '4 min de espera · 2.4 km' : '2 min de espera · 2.4 km'

  const avgFare = calcVehicle === 'taxi' ? 3.2 : 2.1
  const weeklyNet = Math.round(tripsPerDay * avgFare * 6 * 0.85) // 15% comisión Jagoo

  const goTo = (tab: SectionKey) => {
    setActiveTab(tab)
    if (typeof window !== 'undefined') {
      window.scrollTo({ top: 0, behavior: 'smooth' })
    }
  }

  return (
    <div className="min-h-screen bg-[#F6F9F7] text-[#101C15] selection:bg-[#FFD026] selection:text-[#07361B]">
      {/* ── Sticky Frosted Header ── */}
      <header className="sticky top-0 z-40 border-b border-white/10 bg-[#07331A]/92 text-white backdrop-blur-md">
        <div className="mx-auto flex h-[72px] max-w-6xl items-center justify-between gap-4 px-5 sm:px-6">
          <button
            type="button"
            onClick={() => goTo('inicio')}
            className="flex items-center gap-3 text-left transition-opacity hover:opacity-95"
          >
            <div className="flex h-10 w-10 items-center justify-center overflow-hidden rounded-xl bg-white p-0.5 shadow-sm ring-2 ring-[#FFD026]/50">
              <img
                src="/jagoo-logo.png"
                alt="Jagoo Ride"
                className="h-full w-full rounded-lg object-cover"
              />
            </div>
            <div className="leading-tight">
              <span className="block text-[17px] font-extrabold tracking-tight text-white">
                Jagoo Ride
              </span>
              <span className="block text-[11px] font-medium text-[#A9D3BC]">
                Taxi &amp; Moto · Ecuador
              </span>
            </div>
          </button>

          <nav className="hidden items-center gap-1 md:flex">
            {NAV_ITEMS.map((item) => {
              const active = activeTab === item.key
              return (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => goTo(item.key)}
                  className={`rounded-xl px-3.5 py-2 text-sm font-semibold transition-all ${
                    active
                      ? 'bg-white/12 text-[#FFD026]'
                      : 'text-[#D6EAE0] hover:bg-white/[0.06] hover:text-white'
                  }`}
                >
                  {item.label}
                </button>
              )
            })}
          </nav>

          <div className="flex items-center gap-2.5">
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex items-center gap-2 rounded-xl bg-[#FFD026] px-4 py-2 text-xs font-extrabold text-[#07361B] shadow-sm transition-all hover:-translate-y-0.5 hover:bg-[#f5c416]"
            >
              {isAdmin ? 'Ir al Panel' : 'Panel Admin'}
              <ArrowRight className="h-3.5 w-3.5" />
            </Link>
          </div>
        </div>

        {/* Mobile Nav */}
        <div className="flex gap-1 overflow-x-auto border-t border-white/10 px-4 py-2 md:hidden">
          {NAV_ITEMS.map((item) => {
            const active = activeTab === item.key
            return (
              <button
                key={item.key}
                type="button"
                onClick={() => goTo(item.key)}
                className={`whitespace-nowrap rounded-lg px-3 py-1.5 text-xs font-semibold ${
                  active ? 'bg-[#FFD026] text-[#07361B]' : 'text-[#D6EAE0]'
                }`}
              >
                {item.label}
              </button>
            )
          })}
        </div>
      </header>

      {/* ════════════════════════════════════════════════════════════════════ */}
      {/* TAB: INICIO                                                         */}
      {/* ════════════════════════════════════════════════════════════════════ */}
      {activeTab === 'inicio' && (
        <main>
          {/* HERO */}
          <section className="relative overflow-hidden border-b-4 border-[#FFD026] bg-gradient-to-br from-[#062915] via-[#0B4D27] to-[#0E6433] py-16 text-white sm:py-24">
            <div className="pointer-events-none absolute -left-24 top-10 h-72 w-72 rounded-full bg-[#FFD026]/10 blur-3xl" />
            <div className="pointer-events-none absolute -right-24 bottom-0 h-80 w-80 rounded-full bg-[#38BDF8]/10 blur-3xl" />

            <div className="relative mx-auto grid max-w-6xl items-center gap-12 px-5 sm:px-6 lg:grid-cols-12">
              <div className="lg:col-span-6">
                <span className="inline-flex items-center gap-2 rounded-full bg-[#FFD026]/15 px-3.5 py-1.5 text-xs font-bold tracking-wide text-[#FFD026] ring-1 ring-[#FFD026]/40">
                  <Sparkles className="h-3.5 w-3.5" />
                  Movilidad verificada · Taxi y Moto
                </span>

                <h1 className="mt-5 text-4xl font-extrabold leading-[1.06] tracking-tight text-white sm:text-5xl lg:text-[54px]">
                  Muévete rápido y seguro con{' '}
                  <span className="text-[#FFD026]">Jagoo Ride</span>
                </h1>

                <p className="mt-5 max-w-xl text-base leading-relaxed text-[#D8ECE1] sm:text-lg">
                  Pide un taxi o una moto en segundos, sigue la ruta azul en vivo, verifica tu abordaje con{' '}
                  <strong className="text-white">PIN de 4 dígitos</strong> y paga en efectivo o con tu Billetera Jagoo.
                </p>

                <div className="mt-8 flex flex-wrap gap-3">
                  <button
                    type="button"
                    onClick={() => goTo('viaja')}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#FFD026] px-6 py-3.5 text-sm font-extrabold text-[#07361B] shadow-[0_10px_28px_rgba(255,208,38,0.28)] transition-all hover:-translate-y-0.5 hover:bg-[#f5c416]"
                  >
                    Cómo pedir un viaje
                    <ArrowRight className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    onClick={() => goTo('conduce')}
                    className="inline-flex items-center gap-2 rounded-xl border border-white/30 bg-white/10 px-6 py-3.5 text-sm font-bold text-white backdrop-blur-sm transition-all hover:-translate-y-0.5 hover:bg-white/18"
                  >
                    Conducir y ganar dinero
                  </button>
                </div>

                {/* Trust metrics */}
                <div className="mt-10 grid grid-cols-3 gap-4 border-t border-white/15 pt-6">
                  <div>
                    <div className="text-2xl font-extrabold text-[#FFD026]">PIN 4</div>
                    <div className="text-xs text-[#B8DEC7]">Abordaje verificado</div>
                  </div>
                  <div>
                    <div className="text-2xl font-extrabold text-white">10★</div>
                    <div className="text-xs text-[#B8DEC7]">Calificación mutua</div>
                  </div>
                  <div>
                    <div className="text-2xl font-extrabold text-white">24/7</div>
                    <div className="text-xs text-[#B8DEC7]">Seguimiento en vivo</div>
                  </div>
                </div>
              </div>

              {/* Interactive Live Route Preview Card */}
              <div className="relative lg:col-span-6">
                <div className="overflow-hidden rounded-3xl border border-white/15 bg-[#0A351D] p-3 shadow-[0_24px_60px_rgba(0,0,0,0.45)]">
                  <svg
                    className="block h-auto w-full rounded-2xl"
                    viewBox="0 0 520 420"
                    role="img"
                    aria-label="Mapa interactivo de ruta Jagoo Ride"
                  >
                    <rect width="520" height="420" fill="#103B23" />
                    <g fill="#184F30">
                      <rect x="20" y="20" width="110" height="75" rx="10" />
                      <rect x="150" y="20" width="120" height="75" rx="10" />
                      <rect x="290" y="20" width="100" height="75" rx="10" />
                      <rect x="410" y="20" width="90" height="75" rx="10" />
                      <rect x="20" y="115" width="110" height="65" rx="10" />
                      <rect x="150" y="115" width="120" height="65" rx="10" />
                      <rect x="290" y="115" width="210" height="65" rx="10" />
                      <rect x="20" y="200" width="240" height="55" rx="10" />
                      <rect x="350" y="200" width="150" height="55" rx="10" />
                      <rect x="20" y="340" width="120" height="60" rx="10" />
                      <rect x="170" y="355" width="100" height="45" rx="10" />
                      <rect x="380" y="340" width="120" height="60" rx="10" />
                    </g>
                    {/* River */}
                    <path
                      d="M-10 295 C100 265 180 325 290 297 S470 275 540 305"
                      fill="none"
                      stroke="#0A2B18"
                      strokeWidth="26"
                    />
                    {/* Glowing Blue Route Line */}
                    <path
                      d="M78 105 L78 190 L145 190 L145 262 L335 262 L335 352"
                      fill="none"
                      stroke="#38BDF8"
                      strokeOpacity="0.28"
                      strokeWidth="16"
                      strokeLinejoin="round"
                      strokeLinecap="round"
                    />
                    <path
                      id="jagooRoute"
                      d="M78 105 L78 190 L145 190 L145 262 L335 262 L335 352"
                      fill="none"
                      stroke="#0EA5E9"
                      strokeWidth="6"
                      strokeLinejoin="round"
                      strokeLinecap="round"
                    />
                    {/* Origin Pin */}
                    <circle cx="78" cy="105" r="10" fill="#FFFFFF" stroke="#0B5D2E" strokeWidth="5" />
                    {/* Destination Pin */}
                    <circle cx="335" cy="352" r="16" fill="#FFD026" fillOpacity="0.25" />
                    <circle cx="335" cy="352" r="8" fill="#FFD026" stroke="#07361B" strokeWidth="3" />
                    {/* Labels */}
                    <text x="98" y="102" fontSize="13" fill="#E8F5EE" fontWeight="700">
                      Punto de abordaje
                    </text>
                    <text x="355" y="358" fontSize="13" fill="#FFD026" fontWeight="700">
                      Tu destino
                    </text>
                    {/* Moving Vehicle */}
                    <circle r="9" fill="#FFD026" stroke="#062915" strokeWidth="3">
                      <animateMotion dur="7s" repeatCount="indefinite">
                        <mpath href="#jagooRoute" />
                      </animateMotion>
                    </circle>
                  </svg>

                  {/* Floating Interactive Trip Estimator */}
                  <div className="mt-3 rounded-2xl bg-white p-5 text-[#101C15] shadow-lg sm:absolute sm:-bottom-6 sm:-left-6 sm:mt-0 sm:w-[330px]">
                    <div className="flex items-center justify-between">
                      <span className="text-[11px] font-bold uppercase tracking-wider text-[#5A6B60]">
                        Simulador de tarifa
                      </span>
                      <span className="rounded-full bg-[#E9F5EE] px-2.5 py-0.5 text-[11px] font-bold text-[#0B5D2E]">
                        En vivo
                      </span>
                    </div>
                    <p className="mt-1 text-sm font-bold text-[#101C15]">
                      Centro → Terminal Terrestre
                    </p>

                    <div className="mt-3 grid grid-cols-2 gap-1 rounded-xl bg-[#F2F6F4] p-1">
                      <button
                        type="button"
                        onClick={() => setHeroVehicle('taxi')}
                        className={`flex items-center justify-center gap-1.5 rounded-lg py-2 text-xs font-bold transition-all ${
                          heroVehicle === 'taxi'
                            ? 'bg-[#0B5D2E] text-white shadow-sm'
                            : 'text-[#5A6B60] hover:text-[#101C15]'
                        }`}
                      >
                        <CarFront className="h-3.5 w-3.5" />
                        Taxi
                      </button>
                      <button
                        type="button"
                        onClick={() => setHeroVehicle('moto')}
                        className={`flex items-center justify-center gap-1.5 rounded-lg py-2 text-xs font-bold transition-all ${
                          heroVehicle === 'moto'
                            ? 'bg-[#0B5D2E] text-white shadow-sm'
                            : 'text-[#5A6B60] hover:text-[#101C15]'
                        }`}
                      >
                        <Bike className="h-3.5 w-3.5" />
                        Moto
                      </button>
                    </div>

                    <div className="mt-4 flex items-baseline justify-between">
                      <span className="text-3xl font-extrabold tracking-tight text-[#0B5D2E] tabular-nums">
                        ${heroFare.toFixed(2)}
                      </span>
                      <span className="text-xs font-medium text-[#5A6B60]">{heroEta}</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </section>

          {/* TARIFAS CLARAS */}
          <section className="mx-auto max-w-6xl px-5 py-20 sm:px-6">
            <div className="max-w-2xl">
              <span className="text-xs font-bold uppercase tracking-wider text-[#0B5D2E]">
                Transparencia total
              </span>
              <h2 className="mt-2 text-3xl font-extrabold tracking-tight text-[#101C15] sm:text-4xl">
                Conoce tu tarifa antes de pedir
              </h2>
              <p className="mt-3 text-base text-[#5A6B60]">
                Sin sorpresas al bajar. La app calcula el valor estimado con ruta real de Google Maps antes de confirmar.
              </p>
            </div>

            <div className="mt-8 overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white shadow-[0_4px_20px_rgba(11,93,46,0.05)]">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-[#E4ECE7] bg-[#F6F9F7] text-xs font-bold uppercase tracking-wider text-[#5A6B60]">
                  <tr>
                    <th className="px-6 py-4">Concepto</th>
                    <th className="px-6 py-4">Jagoo Taxi</th>
                    <th className="px-6 py-4">Jagoo Moto</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-[#EDF2EF]">
                  <tr className="hover:bg-[#F9FBFA]">
                    <td className="px-6 py-4 font-semibold text-[#101C15]">Tarifa base</td>
                    <td className="px-6 py-4 font-bold text-[#0B5D2E] tabular-nums">$1.50</td>
                    <td className="px-6 py-4 font-bold text-[#0B5D2E] tabular-nums">$1.00</td>
                  </tr>
                  <tr className="hover:bg-[#F9FBFA]">
                    <td className="px-6 py-4 font-semibold text-[#101C15]">Por kilómetro</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">$0.45</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">$0.30</td>
                  </tr>
                  <tr className="hover:bg-[#F9FBFA]">
                    <td className="px-6 py-4 font-semibold text-[#101C15]">Por minuto</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">$0.10</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">$0.05</td>
                  </tr>
                  <tr className="hover:bg-[#F9FBFA]">
                    <td className="px-6 py-4 font-semibold text-[#101C15]">Recargo nocturno</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">1.25x</td>
                    <td className="px-6 py-4 font-semibold tabular-nums">1.25x</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </section>

          {/* 3 CAMINOS */}
          <section className="mx-auto max-w-6xl px-5 pb-20 sm:px-6">
            <div className="grid gap-6 md:grid-cols-3">
              {[
                {
                  icon: Smartphone,
                  title: 'Para pasajeros',
                  desc: 'Pide Taxi o Moto en segundos, comparte tu ubicación GPS en vivo y paga en efectivo o billetera.',
                  cta: 'Ver cómo funciona',
                  tab: 'viaja' as SectionKey,
                },
                {
                  icon: Wallet,
                  title: 'Para conductores',
                  desc: 'Actívate cuando quieras, recibe solicitudes con alerta prioritaria y retira directo a tu banco.',
                  cta: 'Calcular mis ingresos',
                  tab: 'conduce' as SectionKey,
                },
                {
                  icon: ShieldCheck,
                  title: 'Seguridad verificada',
                  desc: 'PIN obligatorio de 4 dígitos, conductores con documentos revisados y botón SOS 911 integrado.',
                  cta: 'Ver medidas de seguridad',
                  tab: 'seguridad' as SectionKey,
                },
              ].map((card) => {
                const Icon = card.icon
                return (
                  <div
                    key={card.title}
                    className="group flex flex-col justify-between rounded-2xl border border-[#E2EAE5] bg-white p-6 shadow-sm transition-all hover:-translate-y-1 hover:border-[#0B5D2E]/40 hover:shadow-lg"
                  >
                    <div>
                      <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-[#E9F5EE] text-[#0B5D2E]">
                        <Icon className="h-6 w-6" />
                      </div>
                      <h3 className="mt-5 text-xl font-bold text-[#101C15]">{card.title}</h3>
                      <p className="mt-2 text-sm leading-relaxed text-[#5A6B60]">{card.desc}</p>
                    </div>
                    <button
                      type="button"
                      onClick={() => goTo(card.tab)}
                      className="mt-6 inline-flex items-center gap-1.5 text-sm font-bold text-[#0B5D2E] group-hover:underline"
                    >
                      {card.cta}
                      <ArrowRight className="h-4 w-4" />
                    </button>
                  </div>
                )
              })}
            </div>
          </section>
        </main>
      )}

      {/* ════════════════════════════════════════════════════════════════════ */}
      {/* TAB: VIAJA                                                          */}
      {/* ════════════════════════════════════════════════════════════════════ */}
      {activeTab === 'viaja' && (
        <main>
          <section className="border-b-4 border-[#FFD026] bg-gradient-to-r from-[#062915] via-[#0B5D2E] to-[#0E6E37] py-16 text-white">
            <div className="mx-auto max-w-6xl px-5 sm:px-6">
              <span className="rounded-full bg-[#FFD026]/20 px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#FFD026]">
                Experiencia Pasajero
              </span>
              <h1 className="mt-3 max-w-2xl text-3xl font-extrabold sm:text-5xl">
                Pide tu Taxi o Moto en 4 pasos simples
              </h1>
              <p className="mt-3 max-w-xl text-base text-[#D6EAE0]">
                Ves el precio exacto, el vehículo en ruta azul en tiempo real y el comprobante directo en tu correo.
              </p>
            </div>
          </section>

          <section className="mx-auto grid max-w-6xl gap-12 px-5 py-16 sm:px-6 lg:grid-cols-12">
            <div className="space-y-6 lg:col-span-7">
              {[
                { step: '01', title: 'Elige tu destino', text: 'Escribe la dirección o marca tu punto exacto en el mapa.' },
                { step: '02', title: 'Selecciona Taxi o Moto', text: 'Compara tarifa y tiempo de llegada. Elige Efectivo o Billetera Jagoo.' },
                { step: '03', title: 'Aborda con tu PIN de 4 dígitos', text: 'Dile el código dorado al conductor para iniciar el viaje con total seguridad.' },
                { step: '04', title: 'Llega, califica y recibe tu comprobante', text: 'Califica sobre 10 estrellas y recibe el recibo automático en tu correo.' },
              ].map((s) => (
                <div
                  key={s.step}
                  className="flex gap-4 rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-xs"
                >
                  <div className="flex h-11 w-11 flex-shrink-0 items-center justify-center rounded-xl bg-[#0B5D2E] text-sm font-extrabold text-[#FFD026]">
                    {s.step}
                  </div>
                  <div>
                    <h3 className="text-base font-bold text-[#101C15]">{s.title}</h3>
                    <p className="mt-1 text-sm text-[#5A6B60]">{s.text}</p>
                  </div>
                </div>
              ))}
            </div>

            <div className="lg:col-span-5">
              <div className="rounded-3xl border border-[#FFD026] bg-gradient-to-br from-[#FFFDF2] to-[#FFF6CC] p-8 shadow-md">
                <div className="flex items-center gap-2 text-xs font-extrabold uppercase tracking-wider text-[#6B5400]">
                  <Lock className="h-4 w-4" />
                  PIN de Abordaje Obligatorio
                </div>
                <h3 className="mt-2 text-2xl font-extrabold text-[#101C15]">
                  Tu código único en pantalla
                </h3>
                <p className="mt-2 text-sm text-[#5A6B60]">
                  El viaje solo comienza cuando el conductor ingresa tu PIN real verificado en base de datos.
                </p>
                <div className="mt-6 grid grid-cols-4 gap-3">
                  {['0', '8', '0', '4'].map((d, i) => (
                    <div
                      key={i}
                      className="flex h-20 items-center justify-center rounded-2xl bg-[#07361B] text-4xl font-extrabold text-[#FFD026] shadow-md"
                    >
                      {d}
                    </div>
                  ))}
                </div>
                <button
                  type="button"
                  onClick={() => goTo('seguridad')}
                  className="mt-6 inline-flex w-full items-center justify-center gap-2 rounded-xl bg-[#0B5D2E] py-3 text-sm font-bold text-white hover:bg-[#094a24]"
                >
                  Ver todas las medidas de seguridad
                  <ArrowRight className="h-4 w-4" />
                </button>
              </div>
            </div>
          </section>
        </main>
      )}

      {/* ════════════════════════════════════════════════════════════════════ */}
      {/* TAB: CONDUCE                                                        */}
      {/* ════════════════════════════════════════════════════════════════════ */}
      {activeTab === 'conduce' && (
        <main>
          <section className="border-b-4 border-[#FFD026] bg-gradient-to-r from-[#062915] via-[#0B5D2E] to-[#0E6E37] py-16 text-white">
            <div className="mx-auto max-w-6xl px-5 sm:px-6">
              <span className="rounded-full bg-[#FFD026]/20 px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#FFD026]">
                Socios Conductores
              </span>
              <h1 className="mt-3 max-w-2xl text-3xl font-extrabold sm:text-5xl">
                Conduce a tu ritmo y retira tus ganancias fácil
              </h1>
              <p className="mt-3 max-w-xl text-base text-[#D6EAE0]">
                Activa &ldquo;En servicio&rdquo; cuando quieras, recibe solicitudes cercanas y transfiere tu saldo a tu cuenta bancaria.
              </p>
            </div>
          </section>

          <section className="mx-auto grid max-w-6xl gap-10 px-5 py-16 sm:px-6 lg:grid-cols-12">
            <div className="rounded-3xl bg-[#07361B] p-8 text-white shadow-xl lg:col-span-6">
              <span className="text-xs font-bold uppercase tracking-wider text-[#FFD026]">
                Calculadora de ingresos semanales
              </span>
              <div className="mt-4 grid grid-cols-2 gap-1.5 rounded-xl bg-white/10 p-1">
                <button
                  type="button"
                  onClick={() => setCalcVehicle('taxi')}
                  className={`rounded-lg py-2.5 text-sm font-bold transition-all ${
                    calcVehicle === 'taxi' ? 'bg-[#FFD026] text-[#07361B]' : 'text-[#D6EAE0]'
                  }`}
                >
                  Taxi
                </button>
                <button
                  type="button"
                  onClick={() => setCalcVehicle('moto')}
                  className={`rounded-lg py-2.5 text-sm font-bold transition-all ${
                    calcVehicle === 'moto' ? 'bg-[#FFD026] text-[#07361B]' : 'text-[#D6EAE0]'
                  }`}
                >
                  Moto
                </button>
              </div>

              <div className="mt-6">
                <div className="flex items-center justify-between text-sm font-semibold">
                  <span>Viajes por día</span>
                  <span className="rounded-lg bg-white/10 px-3 py-1 text-[#FFD026] tabular-nums">
                    {tripsPerDay} viajes
                  </span>
                </div>
                <input
                  type="range"
                  min={4}
                  max={30}
                  value={tripsPerDay}
                  onChange={(e) => setTripsPerDay(Number(e.target.value))}
                  className="mt-3 w-full accent-[#FFD026]"
                />
              </div>

              <div className="mt-8 rounded-2xl bg-white/[0.07] p-5 ring-1 ring-white/10">
                <span className="text-xs font-semibold uppercase tracking-wider text-[#B8DEC7]">
                  Ingreso neto estimado semanal
                </span>
                <div className="mt-1 text-5xl font-extrabold text-[#FFD026] tabular-nums">
                  ${weeklyNet} USD
                </div>
                <p className="mt-2 text-xs text-[#B8DEC7]">
                  Estimado trabajando 6 días a la semana, ya descontando la comisión de plataforma del 15%.
                </p>
              </div>
            </div>

            <div className="space-y-5 lg:col-span-6">
              <h2 className="text-2xl font-extrabold text-[#101C15]">
                Requisitos para activar tu cuenta
              </h2>
              {[
                {
                  title: 'Jagoo Taxi',
                  desc: 'Cédula de identidad, licencia profesional vigente, matrícula del vehículo y foto del taxi.',
                },
                {
                  title: 'Jagoo Moto',
                  desc: 'Cédula, licencia tipo A, matrícula al día y casco reglamentario para el pasajero.',
                },
                {
                  title: 'Verificación rápida',
                  desc: 'Sube las fotos desde la app Jagoo Conductor; el panel administrativo valida tus documentos y activa tu perfil.',
                },
              ].map((req) => (
                <div
                  key={req.title}
                  className="flex items-start gap-3.5 rounded-2xl border border-[#E2EAE5] bg-white p-5 shadow-xs"
                >
                  <CheckCircle2 className="mt-0.5 h-5 w-5 flex-shrink-0 text-[#0B5D2E]" />
                  <div>
                    <h3 className="text-base font-bold text-[#101C15]">{req.title}</h3>
                    <p className="mt-1 text-sm text-[#5A6B60]">{req.desc}</p>
                  </div>
                </div>
              ))}
            </div>
          </section>
        </main>
      )}

      {/* ════════════════════════════════════════════════════════════════════ */}
      {/* TAB: SEGURIDAD                                                      */}
      {/* ════════════════════════════════════════════════════════════════════ */}
      {activeTab === 'seguridad' && (
        <main>
          <section className="border-b-4 border-[#FFD026] bg-gradient-to-r from-[#062915] via-[#0B5D2E] to-[#0E6E37] py-16 text-white">
            <div className="mx-auto max-w-6xl px-5 sm:px-6">
              <span className="rounded-full bg-[#FFD026]/20 px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#FFD026]">
                Centro de Seguridad
              </span>
              <h1 className="mt-3 max-w-2xl text-3xl font-extrabold sm:text-5xl">
                Viajar seguro empieza antes de subir
              </h1>
              <p className="mt-3 max-w-xl text-base text-[#D6EAE0]">
                Protegemos cada trayecto de principio a fin con verificación real, GPS compartido y soporte humano.
              </p>
            </div>
          </section>

          <section className="mx-auto grid max-w-6xl gap-8 px-5 py-16 sm:px-6 md:grid-cols-2">
            <div className="rounded-2xl border border-[#E2EAE5] bg-white p-7 shadow-xs">
              <h2 className="flex items-center gap-2 text-xl font-extrabold text-[#0B5D2E]">
                <MapPin className="h-5 w-5" />
                Para quien viaja
              </h2>
              <ul className="mt-5 space-y-4 text-sm">
                <li>
                  <strong className="block text-[#101C15]">Conductor y placa verificados</strong>
                  <span className="text-[#5A6B60]">Ves foto, calificación sobre 10 estrellas y placa antes de abordar.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">PIN de inicio obligatorio</strong>
                  <span className="text-[#5A6B60]">Ningún viaje puede iniciarse ni cobrarse sin validar tu PIN de 4 dígitos.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">Compartir ruta GPS en vivo</strong>
                  <span className="text-[#5A6B60]">Envía tu ubicación real por WhatsApp o enlace de Google Maps a tus familiares.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">Botón SOS · 911 integrado</strong>
                  <span className="text-[#5A6B60]">Acceso directo a emergencias durante todo el viaje.</span>
                </li>
              </ul>
            </div>

            <div className="rounded-2xl border border-[#E2EAE5] bg-white p-7 shadow-xs">
              <h2 className="flex items-center gap-2 text-xl font-extrabold text-[#0B5D2E]">
                <Star className="h-5 w-5" />
                Para quien conduce
              </h2>
              <ul className="mt-5 space-y-4 text-sm">
                <li>
                  <strong className="block text-[#101C15]">Pasajeros registrados</strong>
                  <span className="text-[#5A6B60]">Cada solicitud muestra el nombre, calificación y punto de recogida exacto.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">Calificación mutua sobre 10 estrellas</strong>
                  <span className="text-[#5A6B60]">Los conductores también evalúan el comportamiento de los pasajeros.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">Billetera y retiros auditados</strong>
                  <span className="text-[#5A6B60]">Cada viaje y retiro queda registrado en un historial inmutable con comprobante.</span>
                </li>
                <li>
                  <strong className="block text-[#101C15]">Botón de emergencia y soporte</strong>
                  <span className="text-[#5A6B60]">Llamada rápida al 911 y atención directa desde el panel operativo.</span>
                </li>
              </ul>
            </div>
          </section>
        </main>
      )}

      {/* ════════════════════════════════════════════════════════════════════ */}
      {/* TAB: AYUDA                                                          */}
      {/* ════════════════════════════════════════════════════════════════════ */}
      {activeTab === 'ayuda' && (
        <main>
          <section className="border-b-4 border-[#FFD026] bg-gradient-to-r from-[#062915] via-[#0B5D2E] to-[#0E6E37] py-16 text-white">
            <div className="mx-auto max-w-6xl px-5 sm:px-6">
              <span className="rounded-full bg-[#FFD026]/20 px-3 py-1 text-xs font-bold uppercase tracking-wider text-[#FFD026]">
                Centro de Ayuda
              </span>
              <h1 className="mt-3 text-3xl font-extrabold sm:text-5xl">
                Preguntas frecuentes
              </h1>
              <p className="mt-3 max-w-xl text-base text-[#D6EAE0]">
                Respuestas rápidas sobre viajes, billetera, recargas, retiros y registro de conductores.
              </p>
            </div>
          </section>

          <section className="mx-auto max-w-4xl px-5 py-16 sm:px-6">
            <div className="space-y-3">
              {FAQS.map((faq, idx) => {
                const isOpen = openFaq === idx
                return (
                  <div
                    key={faq.q}
                    className="overflow-hidden rounded-2xl border border-[#E2EAE5] bg-white shadow-xs"
                  >
                    <button
                      type="button"
                      onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                      className="flex w-full items-center justify-between gap-4 px-6 py-4 text-left font-bold text-[#101C15] hover:bg-[#F9FBFA]"
                    >
                      <span>{faq.q}</span>
                      <ChevronDown
                        className={`h-5 w-5 flex-shrink-0 text-[#0B5D2E] transition-transform ${
                          isOpen ? 'rotate-180' : ''
                        }`}
                      />
                    </button>
                    {isOpen && (
                      <div className="border-t border-[#EDF2EF] px-6 py-4 text-sm leading-relaxed text-[#5A6B60]">
                        {faq.a}
                      </div>
                    )}
                  </div>
                )
              })}
            </div>
          </section>
        </main>
      )}

      {/* ── Footer ── */}
      <footer className="border-t border-white/10 bg-[#062915] py-12 text-white">
        <div className="mx-auto flex max-w-6xl flex-col justify-between gap-8 px-5 sm:px-6 md:flex-row md:items-center">
          <div className="flex items-center gap-3">
            <img
              src="/jagoo-logo.png"
              alt="Jagoo Ride"
              className="h-10 w-10 rounded-xl bg-white p-0.5 object-cover"
            />
            <div>
              <div className="text-base font-extrabold">Jagoo Ride</div>
              <div className="text-xs text-[#9ECAB2]">
                Plataforma segura de movilidad en Taxi y Moto · Ecuador
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-5 text-xs font-semibold text-[#C8E2D3]">
            {NAV_ITEMS.map((item) => (
              <button
                key={item.key}
                type="button"
                onClick={() => goTo(item.key)}
                className="hover:text-[#FFD026]"
              >
                {item.label}
              </button>
            ))}
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="text-[#FFD026] hover:underline"
            >
              Panel Admin
            </Link>
          </div>
        </div>
        <div className="mx-auto mt-8 max-w-6xl border-t border-white/10 px-5 pt-6 text-xs text-[#7FA991] sm:px-6">
          © {new Date().getFullYear()} Jagoo Ride Ecuador. Todos los derechos reservados.
        </div>
      </footer>
    </div>
  )
}
