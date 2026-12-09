import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table'

export default function TripsPage() {
  return (
    <div>
      <h2 className="mb-2 text-2xl font-bold">Historial de Viajes</h2>
      <p className="mb-6 text-muted-foreground">
        Esta sección estará disponible en la Fase D
      </p>

      <div className="rounded-md border bg-white">
        <Table>
          <TableHeader>
            <TableRow>
              <TableHead>Nº viaje</TableHead>
              <TableHead>Pasajero</TableHead>
              <TableHead>Conductor</TableHead>
              <TableHead>Tipo</TableHead>
              <TableHead>Estado</TableHead>
              <TableHead>Tarifa</TableHead>
              <TableHead>Método de pago</TableHead>
              <TableHead>Fecha</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            <TableRow>
              <TableCell colSpan={8} className="text-center text-muted-foreground">
                Sin datos
              </TableCell>
            </TableRow>
          </TableBody>
        </Table>
      </div>
    </div>
  )
}
