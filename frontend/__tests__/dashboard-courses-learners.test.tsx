import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import DashboardPage from '@/app/dashboard/page';
import CoursesPage from '@/app/courses/page';
import CourseDetailPage from '@/app/courses/[id]/page';
import LearnersPage from '@/app/learners/page';
import { useAuth } from '@/context/AuthContext';
import { lmsApi } from '@/lib/api';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: jest.fn(), replace: jest.fn() }),
  usePathname: () => '/courses',
  useParams: () => ({ id: '1' }),
}));

jest.mock('@/context/AuthContext', () => ({
  useAuth: jest.fn(),
}));

jest.mock('@/lib/api', () => ({
  getErrorMessage: (err: unknown, fallback: string) => (err instanceof Error ? err.message : fallback),
  lmsApi: {
    adminDashboard: jest.fn(),
    reportOverview: jest.fn(),
    learnerSummary: jest.fn(),
    myEnrollments: jest.fn(),
    listCourses: jest.fn(),
    createCourse: jest.fn(),
    enroll: jest.fn(),
    updateCourseStatus: jest.fn(),
    deleteCourse: jest.fn(),
    getCourse: jest.fn(),
    getSyllabus: jest.fn(),
    listCourseAssessments: jest.fn(),
    createModule: jest.fn(),
    createLesson: jest.fn(),
    completeLesson: jest.fn(),
    dropEnrollment: jest.fn(),
  },
}));

const sampleCourse = {
  id: 1,
  code: 'SPRING-401',
  title: 'Spring Boot 4',
  description: 'Enterprise Java Microservices',
  category: 'Backend',
  level: 'ADVANCED',
  status: 'PUBLISHED',
  durationHours: 18,
  trainerId: 2,
  trainerName: 'Dr. Vance',
  trainerUsername: 'trainer',
};

describe('Dashboard, Courses, Syllabus, and Learners pages', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  test('DashboardPage renders ADMIN, TRAINER, LEARNER, and error views', async () => {
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 1, username: 'admin', fullName: 'Admin', role: 'ADMIN', active: true, email: 'a@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.adminDashboard as jest.Mock).mockResolvedValueOnce({
      activeProfile: 'dev',
      databaseProduct: 'H2',
      totalUsers: 4,
      activeUsers: 4,
      usersByRole: { ADMIN: 1 },
      totalCourses: 3,
      publishedCourses: 2,
      totalEnrollments: 2,
      completedEnrollments: 1,
      totalAssessments: 1,
      totalAuditLogs: 5,
    });
    (lmsApi.reportOverview as jest.Mock).mockResolvedValueOnce({
      totalCourses: 3,
      publishedCourses: 2,
      totalLearners: 2,
      totalEnrollments: 2,
      completedEnrollments: 1,
      completionRatePercent: 50,
      totalAttempts: 1,
      averageScorePercent: 100,
      passRatePercent: 100,
    });
    const { unmount } = render(<DashboardPage />);
    expect(await screen.findByText('H2')).toBeInTheDocument();
    unmount();

    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 2, username: 'trainer', fullName: 'Trainer', role: 'TRAINER', active: true, email: 't@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.reportOverview as jest.Mock).mockResolvedValueOnce({
      totalCourses: 2,
      publishedCourses: 2,
      totalLearners: 2,
      totalEnrollments: 3,
      completedEnrollments: 1,
      completionRatePercent: 33.3,
      totalAttempts: 1,
      averageScorePercent: 90,
      passRatePercent: 100,
    });
    const { unmount: unmountT } = render(<DashboardPage />);
    expect(await screen.findByText('33.3%')).toBeInTheDocument();
    unmountT();

    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 3, username: 'learner', fullName: 'Alex', role: 'LEARNER', active: true, email: 'l@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.learnerSummary as jest.Mock).mockResolvedValueOnce({
      enrolledCount: 1,
      inProgressCount: 1,
      completedCount: 0,
      averageProgressPercent: 50,
      attemptsCount: 1,
      passedAttemptsCount: 1,
      averageScorePercent: 100,
    });
    (lmsApi.myEnrollments as jest.Mock).mockResolvedValueOnce([
      {
        id: 10,
        learnerId: 3,
        learnerName: 'Alex',
        learnerUsername: 'learner',
        courseId: 1,
        courseCode: 'SPRING-401',
        courseTitle: 'Spring Boot 4',
        status: 'IN_PROGRESS',
        progressPercent: 50,
        enrolledAt: '2026-12-01T00:00:00Z',
        completedLessonIds: [1],
      },
    ]);
    render(<DashboardPage />);
    expect(await screen.findByText(/SPRING-401/)).toBeInTheDocument();

    (lmsApi.learnerSummary as jest.Mock).mockRejectedValueOnce(new Error('Dash err'));
    (lmsApi.myEnrollments as jest.Mock).mockRejectedValueOnce(new Error('Dash err'));
    const { unmount: unmountL } = render(<DashboardPage />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Dash err');
    unmountL();

    (lmsApi.learnerSummary as jest.Mock).mockResolvedValueOnce({
      enrolledCount: 0, inProgressCount: 0, completedCount: 0, averageProgressPercent: 0, attemptsCount: 0, passedAttemptsCount: 0, averageScorePercent: 0,
    });
    (lmsApi.myEnrollments as jest.Mock).mockResolvedValueOnce([]);
    render(<DashboardPage />);
    expect(await screen.findByText(/not enrolled in any courses/i)).toBeInTheDocument();
  });

  test('CoursesPage lists, searches, creates, enrolls, publishes, and deletes courses', async () => {
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 2, username: 'trainer', fullName: 'Trainer', role: 'TRAINER', active: true, email: 't@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.listCourses as jest.Mock).mockResolvedValue([
      sampleCourse,
      { ...sampleCourse, id: 2, code: 'DRF-1', title: 'Draft Course', status: 'DRAFT' },
    ]);
    (lmsApi.createCourse as jest.Mock).mockResolvedValue(sampleCourse);
    (lmsApi.enroll as jest.Mock).mockResolvedValue({});
    (lmsApi.updateCourseStatus as jest.Mock).mockResolvedValue({});
    (lmsApi.deleteCourse as jest.Mock).mockResolvedValue({});

    render(<CoursesPage />);
    expect(await screen.findByText('Spring Boot 4')).toBeInTheDocument();

    fireEvent.click(screen.getByText('+ New Course'));
    fireEvent.change(screen.getByLabelText('Course Code'), { target: { value: 'NEW-101' } });
    fireEvent.change(screen.getByLabelText('Title'), { target: { value: 'New Course' } });
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'A complete enterprise course' } });
    fireEvent.change(screen.getByLabelText('Category'), { target: { value: 'Cloud' } });
    fireEvent.change(screen.getByLabelText('Level'), { target: { value: 'INTERMEDIATE' } });
    fireEvent.change(screen.getByLabelText('Duration (hours)'), { target: { value: '12' } });
    fireEvent.submit(screen.getByText('Save Course').closest('form')!);
    expect(await screen.findByText('Course created successfully')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('Search courses'), { target: { value: 'Spring' } });
    fireEvent.click(screen.getByRole('button', { name: 'Search' }));

    fireEvent.click(screen.getAllByRole('button', { name: 'Enroll' })[0]);
    expect(await screen.findByText('Enrolled in course successfully')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Publish' }));
    await waitFor(() => expect(lmsApi.updateCourseStatus).toHaveBeenCalledWith(2, 'PUBLISHED'));

    fireEvent.click(screen.getAllByRole('button', { name: 'Delete' })[0]);
    expect(await screen.findByText('Course deleted')).toBeInTheDocument();

    // Error branches on CoursesPage
    (lmsApi.createCourse as jest.Mock).mockRejectedValueOnce(new Error('Course conflict'));
    fireEvent.click(screen.getByText('+ New Course'));
    fireEvent.change(screen.getByLabelText('Course Code'), { target: { value: 'DUP' } });
    fireEvent.change(screen.getByLabelText('Title'), { target: { value: 'Dup' } });
    fireEvent.change(screen.getByLabelText('Description'), { target: { value: 'Duplicate course desc' } });
    fireEvent.submit(screen.getByText('Save Course').closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Course conflict');

    (lmsApi.enroll as jest.Mock).mockRejectedValueOnce(new Error('Already enrolled'));
    fireEvent.click(screen.getAllByRole('button', { name: 'Enroll' })[0]);
    expect(await screen.findByRole('alert')).toHaveTextContent('Already enrolled');

    (lmsApi.updateCourseStatus as jest.Mock).mockRejectedValueOnce(new Error('Status err'));
    fireEvent.click(screen.getByRole('button', { name: 'Publish' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Status err');

    (lmsApi.deleteCourse as jest.Mock).mockRejectedValueOnce(new Error('Delete err'));
    fireEvent.click(screen.getAllByRole('button', { name: 'Delete' })[0]);
    expect(await screen.findByRole('alert')).toHaveTextContent('Delete err');

    (lmsApi.listCourses as jest.Mock).mockRejectedValueOnce(new Error('List err'));
    fireEvent.click(screen.getByRole('button', { name: 'Search' }));
    expect(await screen.findByText('List err')).toBeInTheDocument();
  });

  test('CourseDetailPage loads syllabus, adds module & lesson, and marks lesson complete', async () => {
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 2, username: 'trainer', fullName: 'Trainer', role: 'TRAINER', active: true, email: 't@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.getCourse as jest.Mock).mockResolvedValue(sampleCourse);
    (lmsApi.getSyllabus as jest.Mock).mockResolvedValue([
      {
        id: 10,
        courseId: 1,
        title: 'Module 1',
        description: 'Intro',
        sortOrder: 1,
        lessons: [
          { id: 100, moduleId: 10, title: 'Lesson 1', contentType: 'ARTICLE', contentBody: 'Read this', durationMinutes: 15, sortOrder: 1 },
        ],
      },
    ]);
    (lmsApi.listCourseAssessments as jest.Mock).mockResolvedValue([
      { id: 5, courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', title: 'Quiz 1', passingScore: 70, timeLimitMinutes: 20, published: true, questions: [] },
    ]);
    (lmsApi.myEnrollments as jest.Mock).mockResolvedValue([
      { id: 20, learnerId: 2, learnerName: 'Trainer', learnerUsername: 'trainer', courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', status: 'ENROLLED', progressPercent: 0, enrolledAt: '', completedLessonIds: [] },
    ]);
    (lmsApi.createModule as jest.Mock).mockResolvedValue({});
    (lmsApi.createLesson as jest.Mock).mockResolvedValue({});
    (lmsApi.completeLesson as jest.Mock).mockResolvedValue({
      id: 20, learnerId: 2, learnerName: 'Trainer', learnerUsername: 'trainer', courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', status: 'COMPLETED', progressPercent: 100, enrolledAt: '', completedLessonIds: [100],
    });

    render(<CourseDetailPage />);
    expect(await screen.findByText('Lesson 1')).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Mark Complete' }));
    expect(await screen.findByText('Progress updated: 100%')).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText('Module title'), { target: { value: 'Module 2' } });
    fireEvent.change(screen.getByPlaceholderText('Module description'), { target: { value: 'Deep dive' } });
    fireEvent.submit(screen.getByPlaceholderText('Module title').closest('form')!);
    expect(await screen.findByText('Module added')).toBeInTheDocument();

    fireEvent.change(screen.getByDisplayValue('Module 1'), { target: { value: '10' } });
    fireEvent.change(screen.getByPlaceholderText('Lesson title'), { target: { value: 'Lesson 2' } });
    fireEvent.change(screen.getByDisplayValue('ARTICLE'), { target: { value: 'VIDEO' } });
    fireEvent.change(screen.getByPlaceholderText('Lesson body or summary'), { target: { value: 'Video summary' } });
    fireEvent.submit(screen.getByPlaceholderText('Lesson title').closest('form')!);
    expect(await screen.findByText('Lesson added')).toBeInTheDocument();

    (lmsApi.createModule as jest.Mock).mockRejectedValueOnce(new Error('Mod fail'));
    fireEvent.change(screen.getByPlaceholderText('Module title'), { target: { value: 'M3' } });
    fireEvent.submit(screen.getByPlaceholderText('Module title').closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Mod fail');

    (lmsApi.createLesson as jest.Mock).mockRejectedValueOnce(new Error('Lesson fail'));
    fireEvent.change(screen.getByPlaceholderText('Lesson title'), { target: { value: 'L3' } });
    fireEvent.submit(screen.getByPlaceholderText('Lesson title').closest('form')!);
    expect(await screen.findByText('Lesson fail')).toBeInTheDocument();

    (lmsApi.completeLesson as jest.Mock).mockRejectedValueOnce(new Error('Complete fail'));
    // Test empty course detail + complete error via fresh syllabus with uncompleted lesson
    (lmsApi.myEnrollments as jest.Mock).mockResolvedValueOnce([
      { id: 20, learnerId: 2, learnerName: 'Trainer', learnerUsername: 'trainer', courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', status: 'ENROLLED', progressPercent: 0, enrolledAt: '', completedLessonIds: [] },
    ]);
    const { unmount: unmountCd } = render(<CourseDetailPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Mark Complete' }));
    expect(await screen.findByText('Complete fail')).toBeInTheDocument();
    unmountCd();

    (lmsApi.getCourse as jest.Mock).mockResolvedValueOnce(sampleCourse);
    (lmsApi.getSyllabus as jest.Mock).mockResolvedValueOnce([]);
    (lmsApi.listCourseAssessments as jest.Mock).mockResolvedValueOnce([]);
    (lmsApi.myEnrollments as jest.Mock).mockResolvedValueOnce([]);
    const { unmount: unmountEmpty } = render(<CourseDetailPage />);
    expect(await screen.findByText('No modules added yet.')).toBeInTheDocument();
    expect(screen.getByText('No assessments published for this course.')).toBeInTheDocument();
    unmountEmpty();

    (lmsApi.getCourse as jest.Mock).mockRejectedValueOnce(new Error('Course missing'));
    render(<CourseDetailPage />);
    expect(await screen.findByText('Course missing')).toBeInTheDocument();
  });

  test('LearnersPage lists enrollments and drops enrollment', async () => {
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 3, username: 'learner', fullName: 'Alex', role: 'LEARNER', active: true, email: 'l@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
    (lmsApi.myEnrollments as jest.Mock)
      .mockResolvedValueOnce([
        { id: 10, learnerId: 3, learnerName: 'Alex', learnerUsername: 'learner', courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', status: 'IN_PROGRESS', progressPercent: 50, enrolledAt: '', completedLessonIds: [] },
      ])
      .mockResolvedValueOnce([]);
    (lmsApi.dropEnrollment as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Drop err'));

    const { unmount } = render(<LearnersPage />);
    expect(await screen.findByText(/SPRING-401/)).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Drop' }));
    expect(await screen.findByText('No enrollments found.')).toBeInTheDocument();
    unmount();

    (lmsApi.myEnrollments as jest.Mock).mockResolvedValueOnce([
      { id: 11, learnerId: 3, learnerName: 'Alex', learnerUsername: 'learner', courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', status: 'ENROLLED', progressPercent: 0, enrolledAt: '', completedLessonIds: [] },
      { id: 12, learnerId: 3, learnerName: 'Alex', learnerUsername: 'learner', courseId: 2, courseCode: 'NEXT-301', courseTitle: 'Next.js', status: 'DROPPED', progressPercent: 0, enrolledAt: '', completedLessonIds: [] },
    ]);
    const { unmount: unmount2 } = render(<LearnersPage />);
    fireEvent.click(await screen.findByRole('button', { name: 'Drop' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Drop err');
    unmount2();

    (lmsApi.myEnrollments as jest.Mock).mockRejectedValueOnce(new Error('Enrollments offline'));
    render(<LearnersPage />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Enrollments offline');
  });
});
