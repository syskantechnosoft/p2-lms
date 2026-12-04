import React from 'react';
import { render, screen, waitFor, act } from '@testing-library/react';
import {
  ApiError,
  apiRequest,
  clearAuthSession,
  getErrorMessage,
  getStoredRefreshToken,
  getStoredToken,
  getStoredUser,
  lmsApi,
  saveAuthSession,
} from '@/lib/api';
import { canManageCourses, hasRole, isAdmin, NAV_ITEMS } from '@/lib/rbac';
import { AuthProvider, useAuth } from '@/context/AuthContext';
import type { AuthResponse, User } from '@/types/lms';

const sampleUser: User = {
  id: 1,
  username: 'admin',
  email: 'admin@lms.local',
  fullName: 'Admin User',
  role: 'ADMIN',
  active: true,
};

const sampleAuth: AuthResponse = {
  accessToken: 'acc-token',
  refreshToken: 'ref-token',
  tokenType: 'Bearer',
  expiresIn: 3600000,
  user: sampleUser,
};

describe('RBAC helpers', () => {
  test('checks role predicates and navigation list', () => {
    expect(NAV_ITEMS.length).toBeGreaterThanOrEqual(6);
    expect(hasRole('ADMIN', ['ADMIN'])).toBe(true);
    expect(hasRole('LEARNER', ['ADMIN'])).toBe(false);
    expect(hasRole(undefined, ['ADMIN'])).toBe(false);
    expect(canManageCourses('TRAINER')).toBe(true);
    expect(canManageCourses('LEARNER')).toBe(false);
    expect(isAdmin('ADMIN')).toBe(true);
    expect(isAdmin('TRAINER')).toBe(false);
  });
});

describe('API client and token storage', () => {
  beforeEach(() => {
    window.localStorage.clear();
    global.fetch = jest.fn();
  });

  test('stores, reads, and clears session tokens', () => {
    expect(getErrorMessage(new Error('boom'), 'fallback')).toBe('boom');
    expect(getErrorMessage('not-an-error', 'fallback')).toBe('fallback');
    expect(getStoredToken()).toBeNull();
    expect(getStoredRefreshToken()).toBeNull();
    expect(getStoredUser()).toBeNull();

    saveAuthSession(sampleAuth);
    expect(getStoredToken()).toBe('acc-token');
    expect(getStoredRefreshToken()).toBe('ref-token');
    expect(getStoredUser()?.username).toBe('admin');

    window.localStorage.setItem('lms_user', '{broken-json');
    expect(getStoredUser()).toBeNull();

    clearAuthSession();
    expect(getStoredToken()).toBeNull();
  });

  test('apiRequest attaches bearer token and handles errors', async () => {
    saveAuthSession(sampleAuth);
    (global.fetch as jest.Mock).mockResolvedValueOnce({
      ok: true,
      status: 200,
      json: async () => ({ success: true, message: 'ok', data: { id: 42 }, timestamp: '' }),
    });

    const res = await apiRequest<{ id: number }>('/test');
    expect(res.id).toBe(42);
    expect(global.fetch).toHaveBeenCalledWith(
      expect.stringContaining('/test'),
      expect.objectContaining({
        headers: expect.objectContaining({ Authorization: 'Bearer acc-token' }),
      })
    );

    (global.fetch as jest.Mock).mockResolvedValueOnce({
      ok: false,
      status: 403,
      json: async () => ({ success: false, message: '', data: null, timestamp: '' }),
    });
    await expect(apiRequest('/secret')).rejects.toThrow('Request failed with status 403');

    (global.fetch as jest.Mock).mockResolvedValueOnce({
      ok: false,
      status: 500,
      json: async () => {
        throw new Error('bad json');
      },
    });
    await expect(apiRequest('/boom')).rejects.toThrow('Request failed with status 500');
  });

  test('invokes all lmsApi endpoint helpers', async () => {
    saveAuthSession(sampleAuth);
    (global.fetch as jest.Mock).mockResolvedValue({
      ok: true,
      status: 200,
      json: async () => ({ success: true, message: 'ok', data: [], timestamp: '' }),
    });

    await lmsApi.login('admin', 'Admin@123');
    await lmsApi.register({ username: 'u', email: 'u@x.com', password: 'p', fullName: 'U' });
    await lmsApi.refreshToken('ref');
    await lmsApi.logout();
    await lmsApi.me();
    await lmsApi.listUsers({ role: 'ADMIN', active: true, search: 'a' });
    await lmsApi.listUsers();
    await lmsApi.createUser({ username: 'u', email: 'u@x.com', password: 'p', fullName: 'U', role: 'LEARNER' });
    await lmsApi.updateUserStatus(1, false);
    await lmsApi.updateUserRole(1, 'TRAINER');
    await lmsApi.deleteUser(1);
    await lmsApi.listPublicCourses();
    await lmsApi.listCourses({ status: 'PUBLISHED', category: 'CS', search: 'java' });
    await lmsApi.listCourses();
    await lmsApi.getCourse(1);
    await lmsApi.createCourse({ code: 'C1', title: 'T', description: 'Desc 123456', category: 'CS', level: 'BEGINNER', durationHours: 5 });
    await lmsApi.updateCourseStatus(1, 'PUBLISHED');
    await lmsApi.deleteCourse(1);
    await lmsApi.getSyllabus(1);
    await lmsApi.createModule(1, { title: 'M1' });
    await lmsApi.createLesson(1, { title: 'L1', contentType: 'ARTICLE' });
    await lmsApi.enroll(1, 2);
    await lmsApi.myEnrollments();
    await lmsApi.completeLesson(1, 2);
    await lmsApi.dropEnrollment(1);
    await lmsApi.listCourseAssessments(1);
    await lmsApi.getAssessment(1);
    await lmsApi.createAssessment({
      courseId: 1,
      title: 'Q',
      passingScore: 70,
      timeLimitMinutes: 20,
      published: true,
      questions: [{ prompt: 'P', optionA: 'A', optionB: 'B', optionC: 'C', optionD: 'D', correctOption: 'A', points: 10 }],
    });
    await lmsApi.submitAssessment(1, { 1: 'A' });
    await lmsApi.myAttempts();
    await lmsApi.reportOverview();
    await lmsApi.reportCourses();
    await lmsApi.learnerSummary();
    await lmsApi.adminDashboard();
    await lmsApi.adminAuditLogs();
    await lmsApi.adminSettings();
    await lmsApi.upsertSetting('site.name', 'LMS', 'Desc');

    expect((global.fetch as jest.Mock).mock.calls.length).toBeGreaterThanOrEqual(35);
  });
});

function AuthProbe() {
  const { user, login, register, logout } = useAuth();
  return (
    <div>
      <span data-testid="user">{user ? user.username : 'none'}</span>
      <button onClick={() => login('admin', 'Admin@123')}>do-login</button>
      <button onClick={() => register({ username: 'r', email: 'r@x.com', password: 'p', fullName: 'R' })}>do-reg</button>
      <button onClick={() => logout()}>do-logout</button>
    </div>
  );
}

describe('AuthContext', () => {
  beforeEach(() => {
    window.localStorage.clear();
    global.fetch = jest.fn();
  });

  test('loads stored user, logs in, registers, and logs out', async () => {
    saveAuthSession(sampleAuth);
    render(
      <AuthProvider>
        <AuthProbe />
      </AuthProvider>
    );

    await waitFor(() => expect(screen.getByTestId('user')).toHaveTextContent('admin'));

    (global.fetch as jest.Mock).mockRejectedValueOnce(new Error('network'));
    await act(async () => {
      screen.getByText('do-logout').click();
    });
    expect(screen.getByTestId('user')).toHaveTextContent('none');
    await act(async () => {
      screen.getByText('do-logout').click();
    });

    (global.fetch as jest.Mock).mockResolvedValueOnce({
      ok: true,
      json: async () => ({ success: true, message: 'ok', data: sampleAuth, timestamp: '' }),
    });
    await act(async () => {
      screen.getByText('do-login').click();
    });
    expect(screen.getByTestId('user')).toHaveTextContent('admin');

    (global.fetch as jest.Mock).mockResolvedValueOnce({
      ok: true,
      json: async () => ({
        success: true,
        message: 'ok',
        data: { ...sampleAuth, user: { ...sampleUser, username: 'reguser' } },
        timestamp: '',
      }),
    });
    await act(async () => {
      screen.getByText('do-reg').click();
    });
    expect(screen.getByTestId('user')).toHaveTextContent('reguser');
  });

  test('useAuth throws outside AuthProvider', () => {
    const spy = jest.spyOn(console, 'error').mockImplementation(() => {});
    expect(() => render(<AuthProbe />)).toThrow('useAuth must be used inside AuthProvider');
    spy.mockRestore();
  });
});
