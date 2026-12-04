'use client';

import { useParams } from 'next/navigation';
import { ProtectedRoute } from '@/components/ProtectedRoute';
import { CourseDetailView } from '@/features/courses/CourseDetailView';

export default function CourseDetailPage() {
  const params = useParams<{ id: string }>();
  const courseId = Number(params?.id || 0);

  return (
    <ProtectedRoute>
      <CourseDetailView courseId={courseId} />
    </ProtectedRoute>
  );
}
