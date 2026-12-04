'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { useAuth } from '@/context/AuthContext';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { StatCard } from '@/components/StatCard';
import type {
  AdminDashboard,
  Enrollment,
  LearnerSummaryReport,
  PlatformReport,
} from '@/types/lms';

export function DashboardView() {
  const { user } = useAuth();
  const [adminDash, setAdminDash] = useState<AdminDashboard | null>(null);
  const [platformReport, setPlatformReport] = useState<PlatformReport | null>(null);
  const [learnerSummary, setLearnerSummary] = useState<LearnerSummaryReport | null>(null);
  const [enrollments, setEnrollments] = useState<Enrollment[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!user) return;
    const load = async () => {
      try {
        if (user.role === 'ADMIN') {
          const [dash, rep] = await Promise.all([
            lmsApi.adminDashboard(),
            lmsApi.reportOverview(),
          ]);
          setAdminDash(dash);
          setPlatformReport(rep);
        } else if (user.role === 'TRAINER') {
          const rep = await lmsApi.reportOverview();
          setPlatformReport(rep);
        } else {
          const [sum, enr] = await Promise.all([
            lmsApi.learnerSummary(),
            lmsApi.myEnrollments(),
          ]);
          setLearnerSummary(sum);
          setEnrollments(enr);
        }
      } catch (err) {
        setError(getErrorMessage(err, 'Failed to load dashboard'));
      }
    };
    load();
  }, [user]);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Welcome back, {user?.fullName}</h1>
          <p className="page-subtitle">Role workspace: {user?.role}</p>
        </div>
        <Link href="/courses" className="btn btn-primary">
          Browse Courses
        </Link>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}

      {user?.role === 'ADMIN' && adminDash && platformReport && (
        <>
          <div className="grid-cards">
            <StatCard label="Total Users" value={adminDash.totalUsers} hint={`${adminDash.activeUsers} active`} />
            <StatCard label="Courses" value={adminDash.totalCourses} hint={`${adminDash.publishedCourses} published`} />
            <StatCard label="Enrollments" value={adminDash.totalEnrollments} hint={`${platformReport.completionRatePercent}% completion`} />
            <StatCard label="Database" value={adminDash.databaseProduct} hint={`Profile: ${adminDash.activeProfile}`} />
          </div>
          <div className="card">
            <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.5rem' }}>Quick Administration</h2>
            <div style={{ display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
              <Link href="/users" className="btn btn-secondary">Manage Users</Link>
              <Link href="/reports" className="btn btn-secondary">View Analytics</Link>
              <Link href="/admin" className="btn btn-secondary">Audit Logs & Settings</Link>
            </div>
          </div>
        </>
      )}

      {user?.role === 'TRAINER' && platformReport && (
        <div className="grid-cards">
          <StatCard label="My Courses" value={platformReport.totalCourses} hint={`${platformReport.publishedCourses} published`} />
          <StatCard label="Total Enrollments" value={platformReport.totalEnrollments} hint={`${platformReport.completedEnrollments} completed`} />
          <StatCard label="Completion Rate" value={`${platformReport.completionRatePercent}%`} />
          <StatCard label="Avg Assessment Score" value={`${platformReport.averageScorePercent}%`} hint={`${platformReport.passRatePercent}% pass rate`} />
        </div>
      )}

      {user?.role === 'LEARNER' && learnerSummary && (
        <>
          <div className="grid-cards">
            <StatCard label="Enrolled Courses" value={learnerSummary.enrolledCount} hint={`${learnerSummary.inProgressCount} in progress`} />
            <StatCard label="Completed Courses" value={learnerSummary.completedCount} />
            <StatCard label="Average Progress" value={`${learnerSummary.averageProgressPercent}%`} />
            <StatCard label="Average Quiz Score" value={`${learnerSummary.averageScorePercent}%`} hint={`${learnerSummary.passedAttemptsCount}/${learnerSummary.attemptsCount} passed`} />
          </div>
          <div className="card">
            <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>Active Enrollments</h2>
            {enrollments.length === 0 ? (
              <p className="page-subtitle">You are not enrolled in any courses yet.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.85rem' }}>
                {enrollments.map((enr) => (
                  <div key={enr.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: '1rem', flexWrap: 'wrap' }}>
                    <div>
                      <Link href={`/courses/${enr.courseId}`} style={{ fontWeight: 700, color: 'var(--primary)' }}>
                        {enr.courseCode} · {enr.courseTitle}
                      </Link>
                      <div className="page-subtitle">Status: {enr.status}</div>
                    </div>
                    <div style={{ minWidth: '180px' }}>
                      <div style={{ fontSize: '0.8rem', marginBottom: '0.25rem' }}>{enr.progressPercent}% complete</div>
                      <div className="progress-track">
                        <div className="progress-fill" style={{ width: `${enr.progressPercent}%` }} />
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
