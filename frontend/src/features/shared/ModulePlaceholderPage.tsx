import { Card } from '@/components/ui/Card';

export function ModulePlaceholderPage({
  title,
  phase,
  description,
}: {
  title: string;
  phase: string;
  description: string;
}) {
  return (
    <Card className="p-8">
      <span className="rounded-full bg-brand-50 px-3 py-1 text-xs font-semibold text-brand-700">{phase}</span>
      <h1 className="mt-3 text-xl font-bold text-slate-900">{title}</h1>
      <p className="mt-2 max-w-2xl text-sm text-slate-600">{description}</p>
    </Card>
  );
}
