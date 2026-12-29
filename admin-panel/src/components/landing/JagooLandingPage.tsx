'use client'

import { useState } from 'react'
import Link from 'next/link'
import { ArrowRight, Download, Menu, X } from 'lucide-react'

const PASSENGER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-passenger.apk'
const DRIVER_APK_URL =
  'https://github.com/juanpispablo200/jagoo-ride2027/raw/apk-builds/jagoo-ride-tena-driver.apk'

const QUICK_DESTINATIONS = [
  { label: 'Malecón Escénico', eta: '4 min', fare: '$1.75' },
  { label: 'Terminal Terrestre', eta: '6 min', fare: '$2.25' },
  { label: 'Universidad Ikiam', eta: '12 min', fare: '$3.50' },
] as const

export default function JagooLandingPage({ isAdmin }: { isAdmin: boolean }) {
  const [pickup, setPickup] = useState('Parque Central de Tena')
  const [selectedDest, setSelectedDest] = useState<number>(0)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)

  const currentDest = QUICK_DESTINATIONS[selectedDest]

  return (
    <div className="min-h-screen bg-white text-[#111814] selection:bg-[#F2B705] selection:text-[#111814]">
      {/* Header minimalista estilo Uber / Cabify */}
      <header className="sticky top-0 z-50 border-b border-[#ECEFED] bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-[68px] max-w-[1180px] items-center justify-between gap-4 px-5 sm:px-6">
          <a href="#inicio" className="flex items-center gap-2.5">
            <img
              src="/tena-se-mueve-mark.png"
              alt="Tena Se Mueve"
              className="h-9 w-9 object-contain"
            />
            <span className="text-[17px] font-extrabold tracking-tight text-[#111814]">
              Tena Se Mueve
            </span>
          </a>

          <nav className="hidden items-center gap-8 text-[14px] font-semibold text-[#3C4B42] md:flex">
            <a href="#apps" className="transition hover:text-[#00783A]">
              Pasajeros
            </a>
            <a href="#apps" className="transition hover:text-[#00783A]">
              Conductores
            </a>
            <a href="#municipio" className="transition hover:text-[#00783A]">
              GAD Tena
            </a>
          </nav>

          <div className="flex items-center gap-3">
            <a
              href="#descargas"
              className="hidden text-[14px] font-bold text-[#111814] transition hover:text-[#00783A] sm:inline-flex"
            >
              Descargar
            </a>
            <Link
              href={isAdmin ? '/dashboard' : '/login'}
              className="inline-flex items-center rounded-full bg-[#00783A] px-5 py-2.5 text-[13.5px] font-bold text-white transition hover:bg-[#005A2B]"
            >
              {isAdmin ? 'Panel GAD' : 'Consola GAD'}
            </Link>
            <button
              type="button"
              aria-label="Abrir menú"
              onClick={() => setMobileMenuOpen((v) => !v)}
              className="inline-flex h-10 w-10 items-center justify-center rounded-full text-[#111814] transition hover:bg-[#F3F5F4] md:hidden"
            >
              {mobileMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
            </button>
          </div>
        </div>

        {mobileMenuOpen && (
          <div className="border-t border-[#ECEFED] bg-white px-5 py-4 md:hidden">
            <nav className="flex flex-col gap-1 text-[15px] font-semibold text-[#111814]">
              <a
                href="#apps"
                onClick={() => setMobileMenuOpen(false)}
                className="rounded-xl px-3 py-2.5 hover:bg-[#F5F7F6]"
              >
                Pasajeros y Conductores
              </a>
              <a
                href="#municipio"
                onClick={() => setMobileMenuOpen(false)}
                className="rounded-xl px-3 py-2.5 hover:bg-[#F5F7F6]"
              >
                GAD Municipal de Tena
              </a>
              <a
                href="#descargas"
                onClick={() => setMobileMenuOpen(false)}
                className="rounded-xl px-3 py-2.5 hover:bg-[#F5F7F6]"
              >
                Descargar aplicaciones
              </a>
            </nav>
          </div>
        )}
      </header>

      <main>
        {/* Hero directo al grano estilo Uber / Cabify */}
        <section id="inicio" className="bg-white py-10 sm:py-16 lg:py-20">
          <div className="mx-auto grid max-w-[1180px] items-center gap-10 px-5 sm:px-6 lg:grid-cols-12 lg:gap-12">
            {/* Columna izquierda: titular + caja rápida interactiva */}
            <div className="lg:col-span-5">
              <h1 className="text-[40px] font-extrabold leading-[1.04] tracking-[-0.035em] text-[#111814] sm:text-[54px]">
                Muévete por Tena en taxi oficial.
              </h1>

              <p className="mt-4 text-[16px] leading-relaxed text-[#4C5C52]">
                Taxis autorizados en minutos, con código PIN de seguridad y
                respaldo del GAD Municipal de Tena.
              </p>

              {/* Caja de ruta interactiva estilo Uber */}
              <div className="mt-7 space-y-3">
                <div className="relative flex items-center rounded-xl bg-[#F3F5F4] px-4 py-3.5 focus-within:ring-2 focus-within:ring-[#00783A]">
                  <span className="mr-3 h-2.5 w-2.5 shrink-0 rounded-full bg-[#00783A]" />
                  <input
                    type="text"
                    value={pickup}
                    onChange={(e) => setPickup(e.target.value)}
                    aria-label="Punto de recogida"
                    placeholder="¿Dónde te recogemos?"
                    className="w-full bg-transparent text-[14.5px] font-semibold text-[#111814] placeholder:text-[#6B7B71] focus:outline-none"
                  />
                </div>

                <div className="relative flex items-center justify-between rounded-xl bg-[#F3F5F4] px-4 py-3.5">
                  <div className="flex items-center">
                    <span className="mr-3 h-2.5 w-2.5 shrink-0 rounded-[2px] bg-[#F2B705]" />
                    <span className="text-[14.5px] font-semibold text-[#111814]">
                      {currentDest.label}
                    </span>
                  </div>
                  <span className="text-[13px] font-extrabold tabular-nums text-[#00783A]">
                    {currentDest.fare} · {currentDest.eta}
                  </span>
                </div>

                {/* Chips rápidos de Tena */}
                <div className="flex flex-wrap gap-2 pt-0.5">
                  {QUICK_DESTINATIONS.map((dest, i) => (
                    <button
                      key={dest.label}
                      type="button"
                      onClick={() => setSelectedDest(i)}
                      className={`rounded-full px-3.5 py-1.5 text-[12px] font-bold transition ${
                        selectedDest === i
                          ? 'bg-[#111814] text-white'
                          : 'bg-[#F3F5F4] text-[#3C4B42] hover:bg-[#E7ECE9]'
                      }`}
                    >
                      {dest.label}
                    </button>
                  ))}
                </div>

                <div className="flex flex-wrap items-center gap-3 pt-3">
                  <a
                    href={PASSENGER_APK_URL}
                    className="inline-flex items-center gap-2 rounded-xl bg-[#00783A] px-6 py-3.5 text-[14.5px] font-bold text-white transition hover:bg-[#005A2B]"
                  >
                    <Download className="h-4 w-4" />
                    Descargar App Pasajero
                  </a>
                  <a
                    href={DRIVER_APK_URL}
                    className="inline-flex items-center gap-1.5 px-2 py-2 text-[14px] font-bold text-[#111814] underline decoration-[#F2B705] decoration-2 underline-offset-4 transition hover:text-[#00783A]"
                  >
                    Soy conductor
                    <ArrowRight className="h-4 w-4" />
                  </a>
                </div>
              </div>
            </div>

            {/* Columna derecha: fotografía editorial limpia, sin recuadros encima */}
            <div className="lg:col-span-7">
              <div className="overflow-hidden rounded-[28px] bg-[#F3F5F4]">
                <img
                  src="/images/tena-cabify-hero.jpg"
                  alt="Pasajera abordando un taxi oficial amarillo en Tena, Ecuador"
                  className="aspect-[4/3] w-full object-cover"
                />
              </div>
            </div>
          </div>
        </section>

        {/* Dos tarjetas limpias y directas: Pasajeros / Conductores */}
        <section id="apps" className="bg-white py-12 sm:py-16">
          <div className="mx-auto max-w-[1180px] px-5 sm:px-6">
            <h2 className="text-[28px] font-extrabold tracking-[-0.03em] text-[#111814] sm:text-[34px]">
              Hecha para la ciudad
            </h2>

            <div className="mt-8 grid gap-6 md:grid-cols-2">
              {/* Pasajeros */}
              <div className="flex flex-col justify-between rounded-[24px] bg-[#F5F7F6] p-8 sm:p-9">
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-[12px] font-extrabold uppercase tracking-[0.12em] text-[#00783A]">
                      Pasajeros
                    </span>
                    <img
                      src="/icons/tena-v2/pasajeros/inicio.svg"
                      alt=""
                      className="h-11 w-11 object-contain"
                    />
                  </div>
                  <h3 className="mt-5 text-[24px] font-extrabold leading-tight tracking-tight text-[#111814]">
                    Viaja tranquilo con taxis verificados
                  </h3>
                  <p className="mt-3 text-[15px] leading-relaxed text-[#4C5C52]">
                    Mira los taxis cercanos en el mapa, valida tu abordaje con
                    PIN de 4 dígitos y accede al botón ECU 911 cuando lo
                    necesites.
                  </p>
                </div>

                <div className="mt-8">
                  <a
                    href={PASSENGER_APK_URL}
                    className="inline-flex items-center gap-2 rounded-full bg-[#111814] px-6 py-3 text-[13.5px] font-bold text-white transition hover:bg-[#00783A]"
                  >
                    <Download className="h-4 w-4" />
                    Descargar APK Pasajero
                  </a>
                </div>
              </div>

              {/* Conductores */}
              <div className="flex flex-col justify-between rounded-[24px] bg-[#F5F7F6] p-8 sm:p-9">
                <div>
                  <div className="flex items-center justify-between">
                    <span className="text-[12px] font-extrabold uppercase tracking-[0.12em] text-[#00783A]">
                      Conductores de Taxi
                    </span>
                    <img
                      src="/icons/tena-v2/conductores/inicio.svg"
                      alt=""
                      className="h-11 w-11 object-contain"
                    />
                  </div>
                  <h3 className="mt-5 text-[24px] font-extrabold leading-tight tracking-tight text-[#111814]">
                    Más carreras cercanas, sin comisiones fijas
                  </h3>
                  <p className="mt-3 text-[15px] leading-relaxed text-[#4C5C52]">
                    Recibe solicitudes del pasajero más próximo en tu sector y
                    lleva el control diario de tus viajes. 100% exclusivo para
                    taxismo formal.
                  </p>
                </div>

                <div className="mt-8">
                  <a
                    href={DRIVER_APK_URL}
                    className="inline-flex items-center gap-2 rounded-full bg-[#F2B705] px-6 py-3 text-[13.5px] font-extrabold text-[#111814] transition hover:bg-[#E0A800]"
                  >
                    <Download className="h-4 w-4" />
                    Descargar APK Conductor
                  </a>
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Banda Institucional Verde Municipal (Beneficios GAD Tena) */}
        <section id="municipio" className="py-8 sm:py-12">
          <div className="mx-auto max-w-[1180px] px-5 sm:px-6">
            <div className="rounded-[28px] bg-[#006832] px-7 py-12 text-white sm:px-12 sm:py-14">
              <div className="grid items-center gap-10 lg:grid-cols-12">
                <div className="lg:col-span-5">
                  <div className="flex items-center gap-3">
                    <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-white p-1.5">
                      <img
                        src="/tena-escudo.png"
                        alt="Escudo del Cantón Tena"
                        className="h-full w-full object-contain"
                      />
                    </div>
                    <span className="text-[12px] font-extrabold uppercase tracking-[0.14em] text-[#F2B705]">
                      GAD Municipal de Tena
                    </span>
                  </div>

                  <h2 className="mt-5 text-[30px] font-extrabold leading-[1.1] tracking-[-0.03em] sm:text-[38px]">
                    Tecnología a disposición del Municipio.
                  </h2>

                  <p className="mt-4 text-[15px] leading-relaxed text-white/85">
                    Sin porcentajes de comisión impuestos. El GAD define las
                    reglas, aprueba cada unidad y supervisa toda la operación
                    desde una sola consola web.
                  </p>

                  <div className="mt-7">
                    <Link
                      href={isAdmin ? '/dashboard' : '/login'}
                      className="inline-flex items-center gap-2 rounded-full bg-[#F2B705] px-6 py-3.5 text-[14px] font-extrabold text-[#111814] transition hover:bg-[#FFD03B]"
                    >
                      {isAdmin ? 'Ir a la Consola GAD' : 'Ingresar a la Consola GAD'}
                      <ArrowRight className="h-4 w-4" />
                    </Link>
                  </div>
                </div>

                <div className="grid gap-6 sm:grid-cols-2 lg:col-span-7">
                  {[
                    [
                      '100% Taxis formales',
                      'Cero motos e informalidad. Solo operan conductores aprobados por el GAD.',
                    ],
                    [
                      'Seguridad ciudadana',
                      'PIN de 4 dígitos al abordar, GPS en vivo y enlace directo a ECU 911.',
                    ],
                    [
                      '5 roles aislados',
                      'Dirección, Moderación, Tesorería, Publicidad y Auditoría sin mezclarse.',
                    ],
                    [
                      'Publicidad propia',
                      'Difunde avisos del municipio o comercios locales en imagen y video.',
                    ],
                  ].map(([title, desc]) => (
                    <div
                      key={title}
                      className="border-t border-white/20 pt-4"
                    >
                      <h3 className="text-[16px] font-extrabold text-white">
                        {title}
                      </h3>
                      <p className="mt-1.5 text-[13.5px] leading-relaxed text-white/80">
                        {desc}
                      </p>
                    </div>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </section>

        {/* Franja de Descarga Directa estilo Uber */}
        <section id="descargas" className="bg-[#F5F7F6] py-14 sm:py-16">
          <div className="mx-auto max-w-[1180px] px-5 sm:px-6">
            <h2 className="text-[26px] font-extrabold tracking-[-0.03em] text-[#111814] sm:text-[32px]">
              Descarga las aplicaciones
            </h2>

            <div className="mt-7 grid gap-5 md:grid-cols-2">
              <a
                href={PASSENGER_APK_URL}
                className="group flex items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-[0_2px_12px_rgba(17,24,20,0.04)] transition hover:shadow-[0_12px_28px_rgba(0,120,58,0.12)]"
              >
                <div className="flex items-center gap-4">
                  <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-[#F5F7F6] p-2">
                    <img
                      src="/tena-se-mueve-mark.png"
                      alt="App Pasajero"
                      className="h-full w-full object-contain"
                    />
                  </div>
                  <div>
                    <div className="text-[17px] font-extrabold text-[#111814]">
                      Tena Se Mueve
                    </div>
                    <div className="text-[13.5px] text-[#56665C]">
                      App Pasajero · Android APK
                    </div>
                  </div>
                </div>
                <ArrowRight className="h-5 w-5 shrink-0 text-[#00783A] transition-transform group-hover:translate-x-1" />
              </a>

              <a
                href={DRIVER_APK_URL}
                className="group flex items-center justify-between gap-4 rounded-2xl bg-white p-6 shadow-[0_2px_12px_rgba(17,24,20,0.04)] transition hover:shadow-[0_12px_28px_rgba(0,120,58,0.12)]"
              >
                <div className="flex items-center gap-4">
                  <div className="flex h-14 w-14 shrink-0 items-center justify-center rounded-2xl bg-[#FFF7D6] p-2">
                    <img
                      src="/icons/tena-v2/conductores/inicio.svg"
                      alt="App Conductor"
                      className="h-full w-full object-contain"
                    />
                  </div>
                  <div>
                    <div className="text-[17px] font-extrabold text-[#111814]">
                      Tena Se Mueve Conductor
                    </div>
                    <div className="text-[13.5px] text-[#56665C]">
                      App Taxi Oficial · Android APK
                    </div>
                  </div>
                </div>
                <ArrowRight className="h-5 w-5 shrink-0 text-[#00783A] transition-transform group-hover:translate-x-1" />
              </a>
            </div>
          </div>
        </section>
      </main>

      {/* Footer limpio en una sola franja */}
      <footer className="border-t border-[#ECEFED] bg-white py-9 text-[13px] text-[#56665C]">
        <div className="mx-auto flex max-w-[1180px] flex-col items-start justify-between gap-5 px-5 sm:flex-row sm:items-center sm:px-6">
          <div className="flex items-center gap-3">
            <img
              src="/tena-escudo.png"
              alt="Escudo del Cantón Tena"
              className="h-8 w-8 object-contain"
            />
            <div>
              <span className="font-extrabold text-[#111814]">
                Tena Se Mueve
              </span>
              <span className="mx-2 text-[#C8D3CC]">·</span>
              <span>GAD Municipal de Tena</span>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-6 font-semibold">
            <a href={PASSENGER_APK_URL} className="transition hover:text-[#00783A]">
              App Pasajero
            </a>
            <a href={DRIVER_APK_URL} className="transition hover:text-[#00783A]">
              App Conductor
            </a>
            <Link href="/login" className="transition hover:text-[#00783A]">
              Consola GAD
            </Link>
            <span className="text-[#85948B]">© 2026</span>
          </div>
        </div>
      </footer>
    </div>
  )
}
