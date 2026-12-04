'use client';

import React, { useEffect, useState } from 'react';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { StatCard } from '@/components/StatCard';
import type { CourseReport, PlatformReport } from '@/types/lms';

export function ReportsView() {
  const [overview, setOverview] = useState<PlatformReport | null>(null);
  const [courses, setCourses] = useState<CourseReport[]>([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([lmsApi.reportOverview(), lmsApi.reportCourses()])
      .then(([ov, cr]) => {
        setOverview(ov);
        setCourses(cr);
      })
      .catch((err) => setError(getErrorMessage(err, 'Failed to load reports')));
  }, []);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Analytics & Reporting</h1>
          <p className="page-subtitle">Course completion rates, learner engagement, and assessment outcomes</p>
        </div>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}

      {overview && (
        <div className="grid-cards">
          <StatCard label="Total Courses" value={overview.totalCourses} hint={`${overview.publishedCourses} published`} />
          <StatCard label="Total Enrollments" value={overview.totalEnrollments} hint={`${overview.completedEnrollments} completed`} />
          <StatCard label="Completion Rate" value={`${overview.completionRatePercent}%`} />
          <StatCard label="Quiz Pass Rate" value={`${overview.passRatePercent}%`} hint={`Avg score: ${overview.averageScorePercent}%`} />
        </div>
      )}

      <div className="card table-wrap">
        <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>Per-Course Analytics</h2>
        <table>
          <thead>
            <tr>
              <th>Code</th>
              <th>Course</th>
              <th>Trainer</th>
              <th>Enrolled</th>
              <th>Completed</th>
              <th>Avg Progress</th>
              <th>Avg Score</th>
            </tr>
          </thead>
          <tbody>
            {courses.map((c) => (
              <tr key={c.courseId}>
                <td><strong>{c.courseCode}</strong></td>
                <td>{c.courseTitle}</td>
                <td>{c.trainerName}</td>
                <td>{c.enrolledCount}</td>
                <td>{c.completedCount}</td>
                <td>{c.averageProgressPercent}%</td>
                <td>{c.averageAssessmentScore}%</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
