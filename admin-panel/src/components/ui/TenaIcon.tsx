import React from 'react'

export type TenaIconName =
  | 'ajustes'
  | 'calificar'
  | 'cancelar'
  | 'chat'
  | 'conductor'
  | 'destino'
  | 'emergencia'
  | 'ganancias'
  | 'historial'
  | 'inicio'
  | 'llamar'
  | 'notificacion'
  | 'pago'
  | 'pedir-taxi'
  | 'perfil'
  | 'ubicacion'

const TENA_ICON_PATHS: Record<TenaIconName, string[]> = {
  'ajustes': ['M4 7h10M18 7h2M4 17h2M10 17h10', 'M14,7a2,2 0 1,0 4,0a2,2 0 1,0 -4,0', 'M6,17a2,2 0 1,0 4,0a2,2 0 1,0 -4,0'],
  'calificar': ['M12 3l3 6 6 1-4.500 4.500 1 6.500-5.500-3-5.500 3 1-6.500L3 10l6-1z'],
  'cancelar': ['M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0', 'M8 8l8 8M16 8l-8 8'],
  'chat': ['M4 4h16v12H9l-5 4z'],
  'conductor': ['M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0', 'M10,12a2,2 0 1,0 4,0a2,2 0 1,0 -4,0', 'M3 11h7M14 11h7M12 14v7'],
  'destino': ['M5 22V3h13l-3 5 3 5H5'],
  'emergencia': ['M12 3l8 3v6c0 5-4 8-8 9-4-1-8-4-8-9V6zM12 8v5M12 16v.5'],
  'ganancias': ['M4 20V12M10 20V8M16 20v-6M22 20V4M2 20h21'],
  'historial': ['M3,12a9,9 0 1,0 18,0a9,9 0 1,0 -18,0', 'M12 7v5l4 2'],
  'inicio': ['M3 11l9-8 9 8M5 10v10h5v-6h4v6h5V10'],
  'llamar': ['M5 3h4l2 5-3 2a12 12 0 006 6l2-3 5 2v4a2 2 0 01-2 2C10 21 3 14 3 5a2 2 0 012-2z'],
  'notificacion': ['M6 16V10a6 6 0 0112 0v6l2 2H4zM10 21h4'],
  'pago': ['M4,6h16a2,2 0 0,1 2,2v8a2,2 0 0,1 -2,2h-16a2,2 0 0,1 -2,-2v-8a2,2 0 0,1 2,-2z', 'M9,12a3,3 0 1,0 6,0a3,3 0 1,0 -6,0'],
  'pedir-taxi': ['M4 17v-5l2-5h12l2 5v5H4zM4 12h16M7 17v2M17 17v2M10 4h4'],
  'perfil': ['M8,8a4,4 0 1,0 8,0a4,4 0 1,0 -8,0', 'M4 21c0-4 4-6 8-6s8 2 8 6'],
  'ubicacion': ['M12 22s7-7 7-13a7 7 0 00-14 0c0 6 7 13 7 13z', 'M9.5,9a2.5,2.5 0 1,0 5,0a2.5,2.5 0 1,0 -5,0'],
}

interface TenaIconProps extends React.SVGProps<SVGSVGElement> {
  name: TenaIconName
  className?: string
}

export function TenaIcon({ name, className = 'h-5 w-5', ...props }: TenaIconProps) {
  const paths = TENA_ICON_PATHS[name] ?? []
  return (
    <svg
      xmlns="http://www.w3.org/2000/svg"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      strokeWidth={2}
      strokeLinecap="round"
      strokeLinejoin="round"
      className={className}
      aria-hidden="true"
      {...props}
    >
      {paths.map((d, idx) => (
        <path key={idx} d={d} />
      ))}
    </svg>
  )
}
