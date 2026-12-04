'use client';

import React, { useEffect } from 'react';
import { useRouter } from 'next/navigation';
import { useAuth } from '@/context/AuthContext';
import { hasRole } from '@/lib/rbac';
import type { Role } from '@/types/lms';
import { AppShell } from './AppShell';

interface ProtectedRouteProps {
  children: React.ReactNode;
  allowedRoles?: Role[];
}

export function ProtectedRoute({ children, allowedRoles }: ProtectedRouteProps) {
  const { user, loading } = useAuth();
  const router = useRouter();

  useEffect(() => {
    if (!loading && !user) {
      router.replace('/login');
    }
  }, [loading, user, router]);

  if (loading || !user) {
    return (
      <div className="content-wrap" role="status">
        Loading workspace...
      </div>
    );
  }

  if (allowedRoles && !hasRole(user.role, allowedRoles)) {
    return (
      <AppShell>
        <div className="card" role="alert">
          <h1 className="page-title">Access Denied</h1>
          <p className="page-subtitle">
            Your role ({user.role}) does not have permission to view this module.
          </p>
        </div>
      </AppShell>
    );
  }

  return <AppShell>{children}</AppShell>;
}
