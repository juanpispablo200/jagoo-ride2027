import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'

interface StatsCardsItem {
  title: string
  value: number | string
  icon: React.ReactNode
  description?: string
}

interface StatsCardsProps {
  items: StatsCardsItem[]
}

export default function StatsCards({ items }: StatsCardsProps) {
  return (
    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
      {items.map((item) => (
        <Card key={item.title}>
          <CardHeader className="flex flex-row items-center justify-between space-y-0 pb-2">
            <CardTitle className="text-sm font-medium text-muted-foreground">{item.title}</CardTitle>
            <div className="text-muted-foreground">{item.icon}</div>
          </CardHeader>
          <CardContent>
            <div className="text-3xl font-bold">{item.value}</div>
            {item.description && (
              <p className="mt-1 text-xs text-muted-foreground">{item.description}</p>
            )}
          </CardContent>
        </Card>
      ))}
    </div>
  )
}
