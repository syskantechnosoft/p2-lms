import { ProtectedRoute } from '@/components/ProtectedRoute';
import { LearnersView } from '@/features/learners/LearnersView';

export default function LearnersPage() {
  return (
    <ProtectedRoute>
      <LearnersView />
    </ProtectedRoute>
  );
}
