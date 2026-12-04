'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useAuth } from '@/context/AuthContext';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { canManageCourses } from '@/lib/rbac';
import type { Course, CourseLevel, CourseStatus } from '@/types/lms';

export function CoursesView() {
  const { user } = useAuth();
  const [courses, setCourses] = useState<Course[]>([]);
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');
  const [showCreate, setShowCreate] = useState(false);

  const [code, setCode] = useState('');
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [category, setCategory] = useState('Engineering');
  const [level, setLevel] = useState<CourseLevel>('BEGINNER');
  const [durationHours, setDurationHours] = useState(8);

  const loadCourses = useCallback(async (query = '') => {
    try {
      const list = await lmsApi.listCourses({ search: query || undefined });
      setCourses(list);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load courses'));
    }
  }, []);

  useEffect(() => {
    loadCourses();
  }, [loadCourses]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await lmsApi.createCourse({
        code,
        title,
        description,
        category,
        level,
        status: 'PUBLISHED',
        durationHours,
      });
      setMessage('Course created successfully');
      setShowCreate(false);
      setCode('');
      setTitle('');
      setDescription('');
      await loadCourses(search);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to create course'));
    }
  };

  const handleEnroll = async (courseId: number) => {
    setError('');
    setMessage('');
    try {
      await lmsApi.enroll(courseId);
      setMessage('Enrolled in course successfully');
    } catch (err) {
      setError(getErrorMessage(err, 'Enrollment failed'));
    }
  };

  const handleStatusChange = async (courseId: number, status: CourseStatus) => {
    setError('');
    try {
      await lmsApi.updateCourseStatus(courseId, status);
      await loadCourses(search);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update status'));
    }
  };

  const handleDelete = async (courseId: number) => {
    setError('');
    try {
      await lmsApi.deleteCourse(courseId);
      setMessage('Course deleted');
      await loadCourses(search);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to delete course'));
    }
  };

  const manager = canManageCourses(user?.role);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Course Catalog</h1>
          <p className="page-subtitle">Explore published courses, manage curriculum, and enroll</p>
        </div>
        {manager && (
          <button type="button" className="btn btn-primary" onClick={() => setShowCreate((s) => !s)}>
            {showCreate ? 'Cancel' : '+ New Course'}
          </button>
        )}
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}
      {message && <div className="alert-success" role="status">{message}</div>}

      {showCreate && manager && (
        <form onSubmit={handleCreate} className="card form-grid" style={{ marginBottom: '1.5rem' }}>
          <h2 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Create Course</h2>
          <div className="grid-2">
            <div className="field">
              <label htmlFor="course-code">Course Code</label>
              <input id="course-code" className="input" value={code} onChange={(e) => setCode(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="course-title">Title</label>
              <input id="course-title" className="input" value={title} onChange={(e) => setTitle(e.target.value)} required />
            </div>
          </div>
          <div className="field">
            <label htmlFor="course-desc">Description</label>
            <textarea id="course-desc" className="textarea" rows={3} value={description} onChange={(e) => setDescription(e.target.value)} minLength={10} required />
          </div>
          <div className="grid-2">
            <div className="field">
              <label htmlFor="course-cat">Category</label>
              <input id="course-cat" className="input" value={category} onChange={(e) => setCategory(e.target.value)} required />
            </div>
            <div className="field">
              <label htmlFor="course-level">Level</label>
              <select id="course-level" className="select" value={level} onChange={(e) => setLevel(e.target.value as CourseLevel)}>
                <option value="BEGINNER">BEGINNER</option>
                <option value="INTERMEDIATE">INTERMEDIATE</option>
                <option value="ADVANCED">ADVANCED</option>
              </select>
            </div>
            <div className="field">
              <label htmlFor="course-hours">Duration (hours)</label>
              <input id="course-hours" type="number" min={1} className="input" value={durationHours} onChange={(e) => setDurationHours(Number(e.target.value))} required />
            </div>
          </div>
          <div>
            <button type="submit" className="btn btn-primary">Save Course</button>
          </div>
        </form>
      )}

      <div className="card" style={{ marginBottom: '1.25rem', display: 'flex', gap: '0.75rem' }}>
        <input
          aria-label="Search courses"
          className="input"
          placeholder="Search courses by title, code, or description..."
          value={search}
          onChange={(e) => setSearch(e.target.value)}
        />
        <button type="button" className="btn btn-secondary" onClick={() => loadCourses(search)}>
          Search
        </button>
      </div>

      <div className="grid-cards" style={{ gridTemplateColumns: 'repeat(auto-fill, minmax(310px, 1fr))' }}>
        {courses.map((course) => (
          <div key={course.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: '0.65rem' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
              <span className="badge">{course.code}</span>
              <span className={`badge ${course.status === 'PUBLISHED' ? 'badge-success' : 'badge-warning'}`}>
                {course.status}
              </span>
            </div>
            <h3 style={{ fontSize: '1.08rem', fontWeight: 700 }}>{course.title}</h3>
            <p className="page-subtitle" style={{ flex: 1 }}>{course.description}</p>
            <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>
              {course.category} · {course.level} · {course.durationHours}h · {course.trainerName}
            </div>
            <div style={{ display: 'flex', gap: '0.5rem', flexWrap: 'wrap', marginTop: '0.25rem' }}>
              <Link href={`/courses/${course.id}`} className="btn btn-secondary btn-sm">
                Open Syllabus
              </Link>
              {course.status === 'PUBLISHED' && (
                <button type="button" className="btn btn-primary btn-sm" onClick={() => handleEnroll(course.id)}>
                  Enroll
                </button>
              )}
              {manager && course.status !== 'PUBLISHED' && (
                <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleStatusChange(course.id, 'PUBLISHED')}>
                  Publish
                </button>
              )}
              {manager && (
                <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDelete(course.id)}>
                  Delete
                </button>
              )}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
