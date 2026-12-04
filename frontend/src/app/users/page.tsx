import { ProtectedRoute } from '@/components/ProtectedRoute';
import { UsersView } from '@/features/users/UsersView';

export default function UsersPage() {
  return (
    <ProtectedRoute allowedRoles={['ADMIN']}>
      <UsersView />
    </ProtectedRoute>
  );
}
