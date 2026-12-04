'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { getErrorMessage, lmsApi } from '@/lib/api';
import type { Enrollment } from '@/types/lms';

export function LearnersView() {
  const [enrollments, setEnrollments] = useState<Enrollment[]>([]);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    try {
      setEnrollments(await lmsApi.myEnrollments());
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load enrollments'));
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const handleDrop = async (id: number) => {
    setError('');
    try {
      await lmsApi.dropEnrollment(id);
      await load();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to drop enrollment'));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Learning & Enrollments</h1>
          <p className="page-subtitle">Track course completion and resume lessons</p>
        </div>
        <Link href="/courses" className="btn btn-primary">Find Courses</Link>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}

      <div className="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>Course</th>
              <th>Status</th>
              <th>Progress</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {enrollments.length === 0 ? (
              <tr>
                <td colSpan={4}>No enrollments found.</td>
              </tr>
            ) : (
              enrollments.map((enr) => (
                <tr key={enr.id}>
                  <td>
                    <strong>{enr.courseCode}</strong> · {enr.courseTitle}
                  </td>
                  <td>
                    <span className={`badge ${enr.status === 'COMPLETED' ? 'badge-success' : 'badge-warning'}`}>
                      {enr.status}
                    </span>
                  </td>
                  <td style={{ minWidth: '170px' }}>
                    <div style={{ fontSize: '0.82rem', marginBottom: '0.2rem' }}>{enr.progressPercent}%</div>
                    <div className="progress-track">
                      <div className="progress-fill" style={{ width: `${enr.progressPercent}%` }} />
                    </div>
                  </td>
                  <td>
                    <div style={{ display: 'flex', gap: '0.5rem' }}>
                      <Link href={`/courses/${enr.courseId}`} className="btn btn-secondary btn-sm">
                        Continue
                      </Link>
                      {enr.status !== 'DROPPED' && (
                        <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDrop(enr.id)}>
                          Drop
                        </button>
                      )}
                    </div>
                  </td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
