import { ProtectedRoute } from '@/components/ProtectedRoute';
import { AdminView } from '@/features/admin/AdminView';

export default function AdminPage() {
  return (
    <ProtectedRoute allowedRoles={['ADMIN']}>
      <AdminView />
    </ProtectedRoute>
  );
}
