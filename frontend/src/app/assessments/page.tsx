import { ProtectedRoute } from '@/components/ProtectedRoute';
import { AssessmentsView } from '@/features/assessments/AssessmentsView';

export default function AssessmentsPage() {
  return (
    <ProtectedRoute>
      <AssessmentsView />
    </ProtectedRoute>
  );
}
