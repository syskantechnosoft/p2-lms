export type Role = 'ADMIN' | 'TRAINER' | 'LEARNER';
export type CourseLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type CourseStatus = 'DRAFT' | 'PUBLISHED' | 'ARCHIVED';
export type ContentType = 'VIDEO' | 'DOCUMENT' | 'ARTICLE' | 'SLIDES';
export type EnrollmentStatus = 'ENROLLED' | 'IN_PROGRESS' | 'COMPLETED' | 'DROPPED';

export interface ApiEnvelope<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface User {
  id: number;
  username: string;
  email: string;
  fullName: string;
  role: Role;
  active: boolean;
  department?: string | null;
  bio?: string | null;
  createdAt?: string;
  updatedAt?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: User;
}

export interface Course {
  id: number;
  code: string;
  title: string;
  description: string;
  category: string;
  level: CourseLevel;
  status: CourseStatus;
  durationHours: number;
  trainerId: number;
  trainerName: string;
  trainerUsername: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface LessonContent {
  id: number;
  moduleId: number;
  title: string;
  contentType: ContentType;
  contentBody?: string | null;
  resourceUrl?: string | null;
  durationMinutes: number;
  sortOrder: number;
}

export interface CourseModule {
  id: number;
  courseId: number;
  title: string;
  description?: string | null;
  sortOrder: number;
  lessons: LessonContent[];
}

export interface Enrollment {
  id: number;
  learnerId: number;
  learnerName: string;
  learnerUsername: string;
  courseId: number;
  courseCode: string;
  courseTitle: string;
  status: EnrollmentStatus;
  progressPercent: number;
  enrolledAt: string;
  completedAt?: string | null;
  completedLessonIds: number[];
}

export interface Question {
  id: number;
  prompt: string;
  optionA: string;
  optionB: string;
  optionC: string;
  optionD: string;
  correctOption?: string | null;
  points: number;
}

export interface Assessment {
  id: number;
  courseId: number;
  courseCode: string;
  courseTitle: string;
  title: string;
  description?: string | null;
  passingScore: number;
  timeLimitMinutes: number;
  published: boolean;
  questions: Question[];
}

export interface Attempt {
  id: number;
  assessmentId: number;
  assessmentTitle: string;
  courseId: number;
  courseTitle: string;
  learnerId: number;
  learnerName: string;
  scorePercent: number;
  earnedPoints: number;
  totalPoints: number;
  passed: boolean;
  submittedAt: string;
}

export interface PlatformReport {
  totalCourses: number;
  publishedCourses: number;
  totalLearners: number;
  totalEnrollments: number;
  completedEnrollments: number;
  completionRatePercent: number;
  totalAttempts: number;
  averageScorePercent: number;
  passRatePercent: number;
}

export interface CourseReport {
  courseId: number;
  courseCode: string;
  courseTitle: string;
  trainerName: string;
  status: CourseStatus;
  enrolledCount: number;
  completedCount: number;
  averageProgressPercent: number;
  assessmentCount: number;
  attemptCount: number;
  averageAssessmentScore: number;
}

export interface LearnerSummaryReport {
  enrolledCount: number;
  inProgressCount: number;
  completedCount: number;
  averageProgressPercent: number;
  attemptsCount: number;
  passedAttemptsCount: number;
  averageScorePercent: number;
}

export interface AdminDashboard {
  activeProfile: string;
  databaseProduct: string;
  totalUsers: number;
  activeUsers: number;
  usersByRole: Record<string, number>;
  totalCourses: number;
  publishedCourses: number;
  totalEnrollments: number;
  completedEnrollments: number;
  totalAssessments: number;
  totalAuditLogs: number;
}

export interface AuditLog {
  id: number;
  actorUsername: string;
  actorRole: string;
  action: string;
  resourceType: string;
  resourceId?: string | null;
  details?: string | null;
  createdAt: string;
}

export interface SystemSetting {
  id: number;
  settingKey: string;
  settingValue: string;
  description?: string | null;
  updatedBy?: string | null;
  updatedAt?: string;
}
