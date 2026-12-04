import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import HomePage from '@/app/page';
import LoginPage from '@/app/login/page';
import RegisterPage from '@/app/register/page';
import { StatCard } from '@/components/StatCard';
import { AppShell } from '@/components/AppShell';
import { ProtectedRoute } from '@/components/ProtectedRoute';
import { useAuth } from '@/context/AuthContext';
import { lmsApi } from '@/lib/api';

const mockPush = jest.fn();
const mockReplace = jest.fn();

jest.mock('next/navigation', () => ({
  useRouter: () => ({ push: mockPush, replace: mockReplace }),
  usePathname: () => '/dashboard',
}));

jest.mock('@/context/AuthContext', () => ({
  useAuth: jest.fn(),
}));

jest.mock('@/lib/api', () => ({
  getErrorMessage: (err: unknown, fallback: string) => (err instanceof Error ? err.message : fallback),
  lmsApi: {
    listPublicCourses: jest.fn(),
  },
}));

describe('Shared components and Auth pages', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  test('StatCard and AppShell guest fallback render cleanly', () => {
    render(<StatCard label="Users" value={42} hint="All active" />);
    expect(screen.getByText('Users')).toBeInTheDocument();
    expect(screen.getByText('42')).toBeInTheDocument();
    expect(screen.getByText('All active')).toBeInTheDocument();

    (useAuth as jest.Mock).mockReturnValue({ user: null, loading: false, logout: jest.fn() });
    render(<AppShell><div>Guest body</div></AppShell>);
    expect(screen.getByText('GUEST')).toBeInTheDocument();
    expect(screen.getByText('Guest')).toBeInTheDocument();
  });

  test('ProtectedRoute handles loading, unauthenticated redirect, RBAC denial, and authorized shell', async () => {
    (useAuth as jest.Mock).mockReturnValue({ user: null, loading: true, logout: jest.fn() });
    const { rerender } = render(
      <ProtectedRoute>
        <div>Secret</div>
      </ProtectedRoute>
    );
    expect(screen.getByRole('status')).toHaveTextContent('Loading workspace...');

    (useAuth as jest.Mock).mockReturnValue({ user: null, loading: false, logout: jest.fn() });
    rerender(
      <ProtectedRoute>
        <div>Secret</div>
      </ProtectedRoute>
    );
    await waitFor(() => expect(mockReplace).toHaveBeenCalledWith('/login'));

    const mockLogout = jest.fn().mockResolvedValue(undefined);
    (useAuth as jest.Mock).mockReturnValue({
      user: { id: 3, username: 'learner', fullName: 'Alex', role: 'LEARNER', active: true, email: 'l@lms.local' },
      loading: false,
      logout: mockLogout,
    });

    rerender(
      <ProtectedRoute allowedRoles={['ADMIN']}>
        <div>Admin Only</div>
      </ProtectedRoute>
    );
    expect(screen.getByRole('alert')).toHaveTextContent('Access Denied');

    rerender(
      <ProtectedRoute allowedRoles={['LEARNER']}>
        <div>Learner Workspace</div>
      </ProtectedRoute>
    );
    expect(screen.getByText('Learner Workspace')).toBeInTheDocument();
    fireEvent.click(screen.getByText('Sign Out'));
    await waitFor(() => expect(mockLogout).toHaveBeenCalled());
    expect(mockPush).toHaveBeenCalledWith('/login');
  });

  test('HomePage renders published courses and fallback state', async () => {
    (lmsApi.listPublicCourses as jest.Mock).mockResolvedValueOnce([
      {
        id: 1,
        code: 'SPRING-401',
        title: 'Spring Boot 4',
        description: 'Enterprise Java',
        category: 'Backend',
        level: 'ADVANCED',
        status: 'PUBLISHED',
        durationHours: 10,
        trainerId: 2,
        trainerName: 'Dr. Vance',
        trainerUsername: 'trainer',
      },
    ]);
    const { unmount } = render(<HomePage />);
    expect(await screen.findByText('Spring Boot 4')).toBeInTheDocument();
    unmount();

    (lmsApi.listPublicCourses as jest.Mock).mockRejectedValueOnce(new Error('offline'));
    render(<HomePage />);
    expect(await screen.findByText(/Sign in to explore/i)).toBeInTheDocument();
  });

  test('LoginPage handles demo fill, success, and error', async () => {
    const mockLogin = jest.fn().mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Invalid credentials'));
    (useAuth as jest.Mock).mockReturnValue({ login: mockLogin });

    render(<LoginPage />);
    fireEvent.click(screen.getByRole('button', { name: 'Admin' }));
    expect(screen.getByLabelText('Username or Email')).toHaveValue('admin');
    fireEvent.click(screen.getByRole('button', { name: 'Trainer' }));
    fireEvent.click(screen.getByRole('button', { name: 'Learner' }));
    expect(screen.getByLabelText('Username or Email')).toHaveValue('learner');
    fireEvent.change(screen.getByLabelText('Username or Email'), { target: { value: 'admin' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'Admin@123' } });

    fireEvent.submit(screen.getByRole('button', { name: 'Sign In' }).closest('form')!);
    await waitFor(() => expect(mockPush).toHaveBeenCalledWith('/dashboard'));

    fireEvent.submit(screen.getByRole('button', { name: 'Sign In' }).closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Invalid credentials');
  });

  test('RegisterPage handles submission and error', async () => {
    const mockRegister = jest.fn().mockResolvedValueOnce({}).mockRejectedValueOnce(new Error('Duplicate username'));
    (useAuth as jest.Mock).mockReturnValue({ register: mockRegister });

    render(<RegisterPage />);
    fireEvent.change(screen.getByLabelText('Full Name'), { target: { value: 'Jane Doe' } });
    fireEvent.change(screen.getByLabelText('Username'), { target: { value: 'janedoe' } });
    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'jane@lms.local' } });
    fireEvent.change(screen.getByLabelText('Department'), { target: { value: 'Eng' } });
    fireEvent.change(screen.getByLabelText('Password'), { target: { value: 'Secret@123' } });

    fireEvent.submit(screen.getByRole('button', { name: 'Register' }).closest('form')!);
    await waitFor(() => expect(mockPush).toHaveBeenCalledWith('/dashboard'));

    fireEvent.submit(screen.getByRole('button', { name: 'Register' }).closest('form')!);
    expect(await screen.findByRole('alert')).toHaveTextContent('Duplicate username');
  });
});
