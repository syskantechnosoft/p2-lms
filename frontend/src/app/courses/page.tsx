import { ProtectedRoute } from '@/components/ProtectedRoute';
import { CoursesView } from '@/features/courses/CoursesView';

export default function CoursesPage() {
  return (
    <ProtectedRoute>
      <CoursesView />
    </ProtectedRoute>
  );
}
