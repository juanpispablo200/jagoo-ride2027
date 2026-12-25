import type { Metadata } from 'next'
import { Manrope } from 'next/font/google'
import './globals.css'

const manrope = Manrope({
  subsets: ['latin'],
  weight: ['400', '500', '600', '700', '800'],
  variable: '--font-manrope',
  display: 'swap',
})

export const metadata: Metadata = {
  title: 'Jagoo Ride · GAD Municipal de Tena — Alcaldía de la DIGNIDAD',
  description: 'Consola oficial de operaciones y movilidad — Gobierno Autónomo Descentralizado Municipal de Tena, Napo, Ecuador',
}

export default function RootLayout({
  children,
}: {
  children: React.ReactNode
}) {
  return (
    <html lang="es" className={manrope.variable}>
      <body className="font-sans antialiased">{children}</body>
    </html>
  )
}
