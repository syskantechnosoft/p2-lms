import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import AssessmentsPage from '@/app/assessments/page';
import { AssessmentsView } from '@/features/assessments/AssessmentsView';
import ReportsPage from '@/app/reports/page';
import UsersPage from '@/app/users/page';
import AdminPage from '@/app/admin/page';
import { useAuth } from '@/context/AuthContext';
import { lmsApi } from '@/lib/api';

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: jest.fn(), replace: jest.fn() }),
  usePathname: () => '/admin',
}));

jest.mock('@/context/AuthContext', () => ({
  useAuth: jest.fn(),
}));

jest.mock('@/lib/api', () => ({
  getErrorMessage: (err: unknown, fallback: string) => (err instanceof Error ? err.message : fallback),
  lmsApi: {
    listCourses: jest.fn(),
    myAttempts: jest.fn(),
    listCourseAssessments: jest.fn(),
    getAssessment: jest.fn(),
    submitAssessment: jest.fn(),
    createAssessment: jest.fn(),
    reportOverview: jest.fn(),
    reportCourses: jest.fn(),
    listUsers: jest.fn(),
    createUser: jest.fn(),
    updateUserRole: jest.fn(),
    updateUserStatus: jest.fn(),
    adminDashboard: jest.fn(),
    adminAuditLogs: jest.fn(),
    adminSettings: jest.fn(),
    upsertSetting: jest.fn(),
  },
}));

describe('Assessments, Reports, Users, and Administration pages', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 1, username: 'admin', fullName: 'Sarah Admin', role: 'ADMIN', active: true, email: 'a@lms.local' },
      loading: false,
      logout: jest.fn(),
    });
  });

  test('AssessmentsPage allows creating a quiz, switching courses, taking it, and viewing graded result', async () => {
    (lmsApi.listCourses as jest.Mock).mockResolvedValue([
      { id: 1, code: 'SPRING-401', title: 'Spring Boot 4', description: 'D', category: 'CS', level: 'ADVANCED', status: 'PUBLISHED', durationHours: 10, trainerId: 2, trainerName: 'T', trainerUsername: 'trainer' },
      { id: 2, code: 'NEXT-301', title: 'Next.js', description: 'D', category: 'FE', level: 'INTERMEDIATE', status: 'PUBLISHED', durationHours: 8, trainerId: 2, trainerName: 'T', trainerUsername: 'trainer' },
    ]);
    const sampleAssessment = {
      id: 10,
      courseId: 1,
      courseCode: 'SPRING-401',
      courseTitle: 'Spring Boot 4',
      title: 'Security Quiz',
      passingScore: 70,
      timeLimitMinutes: 20,
      published: true,
      questions: [
        { id: 50, prompt: 'Header?', optionA: 'X', optionB: 'Authorization', optionC: 'Y', optionD: 'Z', points: 100 },
      ],
    };
    (lmsApi.listCourseAssessments as jest.Mock).mockResolvedValue([sampleAssessment]);
    (lmsApi.getAssessment as jest.Mock).mockResolvedValue(sampleAssessment);
    (lmsApi.myAttempts as jest.Mock).mockResolvedValue([
      { id: 1, assessmentId: 10, assessmentTitle: 'Security Quiz', courseId: 1, courseTitle: 'Spring Boot 4', learnerId: 1, learnerName: 'Sarah', scorePercent: 100, earnedPoints: 100, totalPoints: 100, passed: true, submittedAt: '' },
    ]);
    (lmsApi.createAssessment as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Create failed'));
    (lmsApi.submitAssessment as jest.Mock)
      .mockResolvedValueOnce({
        id: 2, assessmentId: 10, assessmentTitle: 'Security Quiz', courseId: 1, courseTitle: 'Spring Boot 4', learnerId: 1, learnerName: 'Sarah', scorePercent: 100, earnedPoints: 100, totalPoints: 100, passed: true, submittedAt: '',
      })
      .mockResolvedValueOnce({
        id: 3, assessmentId: 10, assessmentTitle: 'Security Quiz', courseId: 1, courseTitle: 'Spring Boot 4', learnerId: 1, learnerName: 'Sarah', scorePercent: 0, earnedPoints: 0, totalPoints: 100, passed: false, submittedAt: '',
      });

    render(<AssessmentsPage />);
    expect((await screen.findAllByText('Security Quiz')).length).toBeGreaterThanOrEqual(1);

    // Switch course
    fireEvent.change(screen.getByLabelText('Course'), { target: { value: '2' } });
    await waitFor(() => expect(lmsApi.listCourseAssessments).toHaveBeenCalledWith(2));

    // Create quiz form (success + error)
    fireEvent.change(screen.getByPlaceholderText('Quiz title'), { target: { value: 'New Quiz' } });
    fireEvent.change(screen.getByPlaceholderText('Question prompt'), { target: { value: 'Q1?' } });
    fireEvent.change(screen.getByPlaceholderText('Option A'), { target: { value: 'A1' } });
    fireEvent.change(screen.getByPlaceholderText('Option B'), { target: { value: 'B1' } });
    fireEvent.change(screen.getByPlaceholderText('Option C'), { target: { value: 'C1' } });
    fireEvent.change(screen.getByPlaceholderText('Option D'), { target: { value: 'D1' } });
    fireEvent.change(screen.getByDisplayValue('Correct: A'), { target: { value: 'B' } });
    fireEvent.submit(screen.getByText('Publish Quiz').closest('form')!);
    expect(await screen.findByText('Assessment created')).toBeInTheDocument();

    fireEvent.submit(screen.getByText('Publish Quiz').closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Create failed');

    // Start and submit quiz (passed and failed)
    fireEvent.click(screen.getByRole('button', { name: 'Start' }));
    fireEvent.click(screen.getByLabelText(/B\. Authorization/));
    fireEvent.click(screen.getByRole('button', { name: 'Submit Assessment' }));
    expect(await screen.findByText(/100%/)).toBeInTheDocument();

    fireEvent.click(screen.getByRole('button', { name: 'Submit Assessment' }));
    expect(await screen.findByText(/FAILED/)).toBeInTheDocument();

    (lmsApi.submitAssessment as jest.Mock).mockRejectedValueOnce(new Error('Submit err'));
    fireEvent.click(screen.getByRole('button', { name: 'Submit Assessment' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Submit err');

    (lmsApi.listCourseAssessments as jest.Mock).mockRejectedValueOnce(new Error('Switch err'));
    fireEvent.change(screen.getByLabelText('Course'), { target: { value: '1' } });
    expect(await screen.findByText('Switch err')).toBeInTheDocument();
  });

  test('AssessmentsView loads initialAssessmentId and handles empty attempts & load errors', async () => {
    (lmsApi.listCourses as jest.Mock).mockResolvedValueOnce([]);
    (lmsApi.myAttempts as jest.Mock).mockResolvedValueOnce([]);
    const { unmount: unmountEmpty } = render(<AssessmentsView />);
    expect(await screen.findByText(/Select an assessment to start/i)).toBeInTheDocument();
    unmountEmpty();

    (lmsApi.listCourses as jest.Mock).mockResolvedValueOnce([]);
    (lmsApi.myAttempts as jest.Mock).mockResolvedValueOnce([]);
    (lmsApi.getAssessment as jest.Mock).mockResolvedValueOnce({
      id: 10, courseId: 1, courseCode: 'C', courseTitle: 'T', title: 'Direct Quiz', passingScore: 70, timeLimitMinutes: 10, published: true, questions: [],
    });
    const { unmount } = render(<AssessmentsView initialAssessmentId={10} />);
    expect(await screen.findByText('Direct Quiz')).toBeInTheDocument();
    expect(screen.getByText(/No assessments available/i)).toBeInTheDocument();
    unmount();

    (lmsApi.listCourses as jest.Mock).mockRejectedValueOnce(new Error('Load error'));
    (lmsApi.myAttempts as jest.Mock).mockResolvedValue([]);
    render(<AssessmentsView initialAssessmentId={10} />);
    expect(await screen.findByText('Load error')).toBeInTheDocument();
  });

  test('ReportsPage renders platform KPIs, analytics table, and error fallback', async () => {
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
    (lmsApi.reportCourses as jest.Mock).mockResolvedValueOnce([
      { courseId: 1, courseCode: 'SPRING-401', courseTitle: 'Spring Boot 4', trainerName: 'Dr. Vance', status: 'PUBLISHED', enrolledCount: 2, completedCount: 1, averageProgressPercent: 75, assessmentCount: 1, attemptCount: 1, averageAssessmentScore: 100 },
    ]);

    const { unmount } = render(<ReportsPage />);
    expect(await screen.findByText('SPRING-401')).toBeInTheDocument();
    expect(screen.getByText('50%')).toBeInTheDocument();
    unmount();

    (lmsApi.reportOverview as jest.Mock).mockRejectedValueOnce(new Error('Report unavailable'));
    (lmsApi.reportCourses as jest.Mock).mockRejectedValueOnce(new Error('Report unavailable'));
    render(<ReportsPage />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Report unavailable');
  });

  test('UsersPage lists, filters, creates, changes role, toggles status, and handles errors', async () => {
    (lmsApi.listUsers as jest.Mock).mockResolvedValue([
      { id: 3, username: 'learner', email: 'l@lms.local', fullName: 'Alex Rivera', role: 'LEARNER', active: true },
      { id: 4, username: 'inactive', email: 'i@lms.local', fullName: 'Inactive User', role: 'TRAINER', active: false },
    ]);
    (lmsApi.createUser as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('User conflict'));
    (lmsApi.updateUserRole as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Role error'));
    (lmsApi.updateUserStatus as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Status error'));

    render(<UsersPage />);
    expect(await screen.findByText('Alex Rivera')).toBeInTheDocument();

    fireEvent.change(screen.getByLabelText('New user role'), { target: { value: 'TRAINER' } });
    fireEvent.change(screen.getByPlaceholderText('Department'), { target: { value: 'Eng' } });
    fireEvent.change(screen.getByPlaceholderText('Username'), { target: { value: 'u2' } });
    fireEvent.change(screen.getByPlaceholderText('Email'), { target: { value: 'u2@lms.local' } });
    fireEvent.change(screen.getByPlaceholderText('Full Name'), { target: { value: 'User Two' } });
    fireEvent.change(screen.getByPlaceholderText('Password'), { target: { value: 'Pass@123' } });
    fireEvent.submit(screen.getByText('Create User').closest('form')!);
    expect(await screen.findByText('User created')).toBeInTheDocument();

    fireEvent.submit(screen.getByText('Create User').closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('User conflict');

    fireEvent.change(screen.getByPlaceholderText('Search users...'), { target: { value: 'alex' } });
    fireEvent.change(screen.getByLabelText('Filter by role'), { target: { value: 'LEARNER' } });
    fireEvent.click(screen.getByRole('button', { name: 'Apply' }));

    fireEvent.change(screen.getByLabelText('Role for learner'), { target: { value: 'TRAINER' } });
    await waitFor(() => expect(lmsApi.updateUserRole).toHaveBeenCalledWith(3, 'TRAINER'));
    fireEvent.change(screen.getByLabelText('Role for learner'), { target: { value: 'ADMIN' } });
    expect(await screen.findByRole('alert')).toHaveTextContent('Role error');

    fireEvent.click(screen.getByRole('button', { name: 'Deactivate' }));
    await waitFor(() => expect(lmsApi.updateUserStatus).toHaveBeenCalledWith(3, false));
    fireEvent.click(screen.getByRole('button', { name: 'Activate' }));
    expect(await screen.findByRole('alert')).toHaveTextContent('Status error');

    (lmsApi.listUsers as jest.Mock).mockRejectedValueOnce(new Error('Users err'));
    fireEvent.click(screen.getByRole('button', { name: 'Apply' }));
    expect(await screen.findByText('Users err')).toBeInTheDocument();
  });

  test('AdminPage renders dashboard, settings editor, audit logs, and error fallback', async () => {
    (lmsApi.adminDashboard as jest.Mock).mockResolvedValue({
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
    (lmsApi.adminAuditLogs as jest.Mock).mockResolvedValue([
      { id: 1, actorUsername: 'admin', actorRole: 'ADMIN', action: 'LOGIN', resourceType: 'AUTH', resourceId: '1', details: 'Logged in', createdAt: '' },
    ]);
    (lmsApi.adminSettings as jest.Mock).mockResolvedValue([
      { id: 1, settingKey: 'site.name', settingValue: 'Enterprise LMS Portal', description: 'Name' },
    ]);
    (lmsApi.upsertSetting as jest.Mock).mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Save failed'));

    const { unmount } = render(<AdminPage />);
    expect(await screen.findByText('LOGIN')).toBeInTheDocument();
    expect(screen.getByText('Enterprise LMS Portal')).toBeInTheDocument();

    fireEvent.change(screen.getByPlaceholderText('Setting key (e.g. site.name)'), { target: { value: 'site.mode' } });
    fireEvent.change(screen.getByPlaceholderText('Setting value'), { target: { value: 'live' } });
    fireEvent.change(screen.getByPlaceholderText('Description'), { target: { value: 'Mode' } });
    fireEvent.submit(screen.getByText('Save Setting').closest('form')!);
    expect(await screen.findByText('System setting saved')).toBeInTheDocument();

    fireEvent.submit(screen.getByText('Save Setting').closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Save failed');
    unmount();

    (lmsApi.adminDashboard as jest.Mock).mockRejectedValueOnce(new Error('Admin denied'));
    (lmsApi.adminAuditLogs as jest.Mock).mockRejectedValueOnce(new Error('Admin denied'));
    (lmsApi.adminSettings as jest.Mock).mockRejectedValueOnce(new Error('Admin denied'));
    render(<AdminPage />);
    expect(await screen.findByRole('alert')).toHaveTextContent('Admin denied');
  });
});
