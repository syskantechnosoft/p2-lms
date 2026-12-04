import type {
  AdminDashboard,
  ApiEnvelope,
  Assessment,
  Attempt,
  AuditLog,
  AuthResponse,
  Course,
  CourseLevel,
  CourseModule,
  CourseReport,
  CourseStatus,
  Enrollment,
  LearnerSummaryReport,
  LessonContent,
  PlatformReport,
  Role,
  SystemSetting,
  User,
  ContentType,
} from '@/types/lms';

const API_BASE = process.env.NEXT_PUBLIC_API_BASE_URL || 'http://localhost:8080/api/v1';

const TOKEN_KEY = 'lms_access_token';
const REFRESH_KEY = 'lms_refresh_token';
const USER_KEY = 'lms_user';

export function getStoredToken(): string | null {
  if (typeof window === 'undefined') return null;
  return window.localStorage.getItem(TOKEN_KEY);
}

export function getStoredRefreshToken(): string | null {
  if (typeof window === 'undefined') return null;
  return window.localStorage.getItem(REFRESH_KEY);
}

export function getStoredUser(): User | null {
  if (typeof window === 'undefined') return null;
  const raw = window.localStorage.getItem(USER_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as User;
  } catch {
    return null;
  }
}

export function saveAuthSession(auth: AuthResponse): void {
  if (typeof window === 'undefined') return;
  window.localStorage.setItem(TOKEN_KEY, auth.accessToken);
  window.localStorage.setItem(REFRESH_KEY, auth.refreshToken);
  window.localStorage.setItem(USER_KEY, JSON.stringify(auth.user));
}

export function clearAuthSession(): void {
  if (typeof window === 'undefined') return;
  window.localStorage.removeItem(TOKEN_KEY);
  window.localStorage.removeItem(REFRESH_KEY);
  window.localStorage.removeItem(USER_KEY);
}

export class ApiError extends Error {
  status: number;
  constructor(message: string, status: number) {
    super(message);
    this.status = status;
  }
}

export function getErrorMessage(err: unknown, fallback: string): string {
  return err instanceof Error ? err.message : fallback;
}

export async function apiRequest<T>(
  path: string,
  options: RequestInit = {},
  includeAuth = true
): Promise<T> {
  const headers: Record<string, string> = {
    'Content-Type': 'application/json',
    ...((options.headers as Record<string, string>) || {}),
  };

  if (includeAuth) {
    const token = getStoredToken();
    if (token) {
      headers['Authorization'] = `Bearer ${token}`;
    }
  }

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  const payload = (await response.json().catch(() => null)) as ApiEnvelope<T> | null;
  if (!response.ok || !payload || !payload.success) {
    throw new ApiError(payload?.message || `Request failed with status ${response.status}`, response.status);
  }
  return payload.data;
}

export const lmsApi = {
  // Module 1: Auth
  login: (usernameOrEmail: string, password: string) =>
    apiRequest<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ usernameOrEmail, password }),
    }, false),

  register: (body: { username: string; email: string; password: string; fullName: string; department?: string }) =>
    apiRequest<AuthResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify(body),
    }, false),

  refreshToken: (refreshToken: string) =>
    apiRequest<AuthResponse>('/auth/refresh', {
      method: 'POST',
      body: JSON.stringify({ refreshToken }),
    }, false),

  logout: () => apiRequest<void>('/auth/logout', { method: 'POST' }),
  me: () => apiRequest<User>('/auth/me'),

  // Module 2: Users
  listUsers: (params?: { role?: Role; active?: boolean; search?: string }) => {
    const q = new URLSearchParams();
    if (params?.role) q.set('role', params.role);
    if (params?.active !== undefined) q.set('active', String(params.active));
    if (params?.search) q.set('search', params.search);
    const qs = q.toString();
    return apiRequest<User[]>(`/users${qs ? `?${qs}` : ''}`);
  },
  createUser: (body: { username: string; email: string; password: string; fullName: string; role: Role; department?: string; bio?: string }) =>
    apiRequest<User>('/users', { method: 'POST', body: JSON.stringify(body) }),
  updateUserStatus: (id: number, active: boolean) =>
    apiRequest<User>(`/users/${id}/status?active=${active}`, { method: 'PATCH' }),
  updateUserRole: (id: number, role: Role) =>
    apiRequest<User>(`/users/${id}/role?role=${role}`, { method: 'PATCH' }),
  deleteUser: (id: number) =>
    apiRequest<void>(`/users/${id}`, { method: 'DELETE' }),

  // Module 3: Courses
  listPublicCourses: () => apiRequest<Course[]>('/courses/public', {}, false),
  listCourses: (params?: { status?: CourseStatus; category?: string; search?: string }) => {
    const q = new URLSearchParams();
    if (params?.status) q.set('status', params.status);
    if (params?.category) q.set('category', params.category);
    if (params?.search) q.set('search', params.search);
    const qs = q.toString();
    return apiRequest<Course[]>(`/courses${qs ? `?${qs}` : ''}`);
  },
  getCourse: (id: number) => apiRequest<Course>(`/courses/${id}`),
  createCourse: (body: {
    code: string;
    title: string;
    description: string;
    category: string;
    level: CourseLevel;
    status?: CourseStatus;
    durationHours: number;
  }) => apiRequest<Course>('/courses', { method: 'POST', body: JSON.stringify(body) }),
  updateCourseStatus: (id: number, status: CourseStatus) =>
    apiRequest<Course>(`/courses/${id}/status?status=${status}`, { method: 'PATCH' }),
  deleteCourse: (id: number) => apiRequest<void>(`/courses/${id}`, { method: 'DELETE' }),

  // Module 5: Content
  getSyllabus: (courseId: number) => apiRequest<CourseModule[]>(`/courses/${courseId}/modules`),
  createModule: (courseId: number, body: { title: string; description?: string; sortOrder?: number }) =>
    apiRequest<CourseModule>(`/courses/${courseId}/modules`, { method: 'POST', body: JSON.stringify(body) }),
  createLesson: (moduleId: number, body: { title: string; contentType: ContentType; contentBody?: string; resourceUrl?: string; durationMinutes?: number; sortOrder?: number }) =>
    apiRequest<LessonContent>(`/modules/${moduleId}/lessons`, { method: 'POST', body: JSON.stringify(body) }),

  // Module 4: Learners
  enroll: (courseId: number, learnerId?: number) =>
    apiRequest<Enrollment>('/enrollments', { method: 'POST', body: JSON.stringify({ courseId, learnerId }) }),
  myEnrollments: () => apiRequest<Enrollment[]>('/enrollments/my'),
  completeLesson: (enrollmentId: number, lessonId: number) =>
    apiRequest<Enrollment>(`/enrollments/${enrollmentId}/lessons/${lessonId}/complete`, { method: 'POST' }),
  dropEnrollment: (enrollmentId: number) =>
    apiRequest<Enrollment>(`/enrollments/${enrollmentId}/drop`, { method: 'PATCH' }),

  // Module 6: Assessments & Reporting
  listCourseAssessments: (courseId: number) => apiRequest<Assessment[]>(`/assessments/course/${courseId}`),
  getAssessment: (id: number) => apiRequest<Assessment>(`/assessments/${id}`),
  createAssessment: (body: {
    courseId: number;
    title: string;
    description?: string;
    passingScore: number;
    timeLimitMinutes: number;
    published: boolean;
    questions: Array<{
      prompt: string;
      optionA: string;
      optionB: string;
      optionC: string;
      optionD: string;
      correctOption: string;
      points: number;
    }>;
  }) => apiRequest<Assessment>('/assessments', { method: 'POST', body: JSON.stringify(body) }),
  submitAssessment: (id: number, answers: Record<number, string>) =>
    apiRequest<Attempt>(`/assessments/${id}/submit`, { method: 'POST', body: JSON.stringify({ answers }) }),
  myAttempts: () => apiRequest<Attempt[]>('/assessments/attempts/my'),
  reportOverview: () => apiRequest<PlatformReport>('/reports/overview'),
  reportCourses: () => apiRequest<CourseReport[]>('/reports/courses'),
  learnerSummary: () => apiRequest<LearnerSummaryReport>('/reports/my-summary'),

  // Module 7: Admin
  adminDashboard: () => apiRequest<AdminDashboard>('/admin/dashboard'),
  adminAuditLogs: () => apiRequest<AuditLog[]>('/admin/audit-logs'),
  adminSettings: () => apiRequest<SystemSetting[]>('/admin/settings'),
  upsertSetting: (key: string, settingValue: string, description?: string) =>
    apiRequest<SystemSetting>(`/admin/settings/${encodeURIComponent(key)}`, {
      method: 'PUT',
      body: JSON.stringify({ settingValue, description }),
    }),
};
