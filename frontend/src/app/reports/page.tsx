import { ProtectedRoute } from '@/components/ProtectedRoute';
import { ReportsView } from '@/features/reports/ReportsView';

export default function ReportsPage() {
  return (
    <ProtectedRoute allowedRoles={['ADMIN', 'TRAINER']}>
      <ReportsView />
    </ProtectedRoute>
  );
}
