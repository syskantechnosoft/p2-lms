'use client';

import React, { useEffect, useState } from 'react';
import Link from 'next/link';
import { lmsApi } from '@/lib/api';
import type { Course } from '@/types/lms';

export default function HomePage() {
  const [courses, setCourses] = useState<Course[]>([]);

  useEffect(() => {
    lmsApi.listPublicCourses().then(setCourses).catch(() => setCourses([]));
  }, []);

  return (
    <div style={{ minHeight: '100vh', background: 'var(--bg)', padding: '2.5rem 1.5rem' }}>
      <div style={{ maxWidth: '1080px', margin: '0 auto' }}>
        <header className="card" style={{ marginBottom: '2rem', padding: '2rem' }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', justifyContent: 'space-between', alignItems: 'center', gap: '1rem' }}>
            <div>
              <span className="badge">Spring Boot 4.2 + Next.js TypeScript</span>
              <h1 className="page-title" style={{ marginTop: '0.65rem', fontSize: '2rem' }}>
                Enterprise Learning Management System
              </h1>
              <p className="page-subtitle" style={{ marginTop: '0.4rem', maxWidth: '640px' }}>
                Role-based enterprise training platform with JWT authentication, modular course content, interactive assessments, real-time progress tracking, and multi-environment persistence.
              </p>
            </div>
            <div style={{ display: 'flex', gap: '0.75rem' }}>
              <Link href="/login" className="btn btn-primary">
                Sign In
              </Link>
              <Link href="/register" className="btn btn-secondary">
                Register
              </Link>
            </div>
          </div>
        </header>

        <section>
          <h2 style={{ fontSize: '1.25rem', fontWeight: 700, marginBottom: '1rem' }}>
            Featured Published Courses
          </h2>
          {courses.length === 0 ? (
            <div className="card">
              <p className="page-subtitle">Sign in to explore the full Enterprise LMS catalog and start learning.</p>
            </div>
          ) : (
            <div className="grid-cards" style={{ gridTemplateColumns: 'repeat(auto-fill, minmax(300px, 1fr))' }}>
              {courses.map((course) => (
                <div key={course.id} className="card">
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: '0.5rem' }}>
                    <span className="badge">{course.code}</span>
                    <span className="badge badge-success">{course.level}</span>
                  </div>
                  <h3 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.35rem' }}>{course.title}</h3>
                  <p className="page-subtitle" style={{ marginBottom: '0.75rem' }}>{course.description}</p>
                  <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
                    Instructor: <strong>{course.trainerName}</strong> · {course.durationHours}h
                  </div>
                </div>
              ))}
            </div>
          )}
        </section>
      </div>
    </div>
  );
}
