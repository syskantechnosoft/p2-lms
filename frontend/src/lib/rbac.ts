import type { Role } from '@/types/lms';

export interface NavItem {
  label: string;
  href: string;
  roles: Role[];
}

export const NAV_ITEMS: NavItem[] = [
  { label: 'Dashboard', href: '/dashboard', roles: ['ADMIN', 'TRAINER', 'LEARNER'] },
  { label: 'Courses', href: '/courses', roles: ['ADMIN', 'TRAINER', 'LEARNER'] },
  { label: 'My Learning', href: '/learners', roles: ['ADMIN', 'TRAINER', 'LEARNER'] },
  { label: 'Assessments', href: '/assessments', roles: ['ADMIN', 'TRAINER', 'LEARNER'] },
  { label: 'Reports', href: '/reports', roles: ['ADMIN', 'TRAINER'] },
  { label: 'Users', href: '/users', roles: ['ADMIN'] },
  { label: 'Administration', href: '/admin', roles: ['ADMIN'] },
];

export function hasRole(userRole: Role | undefined | null, allowed: Role[]): boolean {
  if (!userRole) return false;
  return allowed.includes(userRole);
}

export function canManageCourses(userRole: Role | undefined | null): boolean {
  return hasRole(userRole, ['ADMIN', 'TRAINER']);
}

export function isAdmin(userRole: Role | undefined | null): boolean {
  return userRole === 'ADMIN';
}
