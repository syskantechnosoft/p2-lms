'use client';

import React, { useCallback, useEffect, useState } from 'react';
import Link from 'next/link';
import { useAuth } from '@/context/AuthContext';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { canManageCourses } from '@/lib/rbac';
import type { Assessment, ContentType, Course, CourseModule, Enrollment } from '@/types/lms';

export function CourseDetailView({ courseId }: { courseId: number }) {
  const { user } = useAuth();
  const [course, setCourse] = useState<Course | null>(null);
  const [syllabus, setSyllabus] = useState<CourseModule[]>([]);
  const [assessments, setAssessments] = useState<Assessment[]>([]);
  const [enrollment, setEnrollment] = useState<Enrollment | null>(null);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [modTitle, setModTitle] = useState('');
  const [modDesc, setModDesc] = useState('');
  const [lessonTitle, setLessonTitle] = useState('');
  const [lessonType, setLessonType] = useState<ContentType>('ARTICLE');
  const [lessonBody, setLessonBody] = useState('');
  const [targetModuleId, setTargetModuleId] = useState<number>(0);

  const loadData = useCallback(async () => {
    try {
      const [c, mods, assess, myEnrs] = await Promise.all([
        lmsApi.getCourse(courseId),
        lmsApi.getSyllabus(courseId),
        lmsApi.listCourseAssessments(courseId),
        lmsApi.myEnrollments(),
      ]);
      setCourse(c);
      setSyllabus(mods);
      if (mods.length > 0 && targetModuleId === 0) {
        setTargetModuleId(mods[0].id);
      }
      setAssessments(assess);
      setEnrollment(myEnrs.find((e) => e.courseId === courseId) || null);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load course details'));
    }
  }, [courseId, targetModuleId]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const handleAddModule = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    try {
      await lmsApi.createModule(courseId, { title: modTitle, description: modDesc, sortOrder: syllabus.length + 1 });
      setModTitle('');
      setModDesc('');
      setMessage('Module added');
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to add module'));
    }
  };

  const handleAddLesson = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!targetModuleId) return;
    setError('');
    try {
      await lmsApi.createLesson(targetModuleId, {
        title: lessonTitle,
        contentType: lessonType,
        contentBody: lessonBody,
        durationMinutes: 15,
        sortOrder: 1,
      });
      setLessonTitle('');
      setLessonBody('');
      setMessage('Lesson added');
      await loadData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to add lesson'));
    }
  };

  const handleCompleteLesson = async (lessonId: number) => {
    if (!enrollment) return;
    setError('');
    try {
      const updated = await lmsApi.completeLesson(enrollment.id, lessonId);
      setEnrollment(updated);
      setMessage(`Progress updated: ${updated.progressPercent}%`);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to mark lesson complete'));
    }
  };

  const manager = canManageCourses(user?.role);

  return (
    <div>
      {error && <div className="alert-error" role="alert">{error}</div>}
      {message && <div className="alert-success" role="status">{message}</div>}

      {course && (
        <div className="card" style={{ marginBottom: '1.5rem' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: '1rem' }}>
            <div>
              <span className="badge">{course.code}</span>{' '}
              <span className="badge badge-success">{course.level}</span>
              <h1 className="page-title" style={{ marginTop: '0.5rem' }}>{course.title}</h1>
              <p className="page-subtitle">{course.description}</p>
            </div>
            {enrollment && (
              <div style={{ minWidth: '210px' }}>
                <div style={{ fontWeight: 600, fontSize: '0.9rem' }}>
                  My Progress: {enrollment.progressPercent}% ({enrollment.status})
                </div>
                <div className="progress-track" style={{ marginTop: '0.4rem' }}>
                  <div className="progress-fill" style={{ width: `${enrollment.progressPercent}%` }} />
                </div>
              </div>
            )}
          </div>
        </div>
      )}

      <div className="grid-2">
        <div className="card">
          <h2 style={{ fontSize: '1.1rem', fontWeight: 700, marginBottom: '0.9rem' }}>Course Modules & Content</h2>
          {syllabus.length === 0 ? (
            <p className="page-subtitle">No modules added yet.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
              {syllabus.map((mod) => (
                <div key={mod.id} style={{ border: '1px solid var(--border)', borderRadius: '8px', padding: '0.9rem' }}>
                  <h3 style={{ fontSize: '1rem', fontWeight: 700 }}>{mod.title}</h3>
                  {mod.description && <p className="page-subtitle" style={{ marginBottom: '0.5rem' }}>{mod.description}</p>}
                  <ul style={{ listStyle: 'none', display: 'flex', flexDirection: 'column', gap: '0.5rem' }}>
                    {mod.lessons.map((lesson) => {
                      const done = enrollment?.completedLessonIds.includes(lesson.id);
                      return (
                        <li
                          key={lesson.id}
                          style={{
                            display: 'flex',
                            justifyContent: 'space-between',
                            alignItems: 'center',
                            gap: '0.5rem',
                            background: 'var(--surface-muted)',
                            padding: '0.55rem 0.75rem',
                            borderRadius: '6px',
                          }}
                        >
                          <div>
                            <div style={{ fontWeight: 600, fontSize: '0.9rem' }}>
                              {lesson.title} <span className="badge">{lesson.contentType}</span>
                            </div>
                            {lesson.contentBody && (
                              <div style={{ fontSize: '0.82rem', color: 'var(--text-muted)' }}>{lesson.contentBody}</div>
                            )}
                          </div>
                          {enrollment && (
                            <button
                              type="button"
                              disabled={done}
                              className={`btn btn-sm ${done ? 'btn-secondary' : 'btn-primary'}`}
                              onClick={() => handleCompleteLesson(lesson.id)}
                            >
                              {done ? 'Completed' : 'Mark Complete'}
                            </button>
                          )}
                        </li>
                      );
                    })}
                  </ul>
                </div>
              ))}
            </div>
          )}
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: '1rem' }}>
          <div className="card">
            <h2 style={{ fontSize: '1.1rem', fontWeight: 700, marginBottom: '0.75rem' }}>Course Assessments</h2>
            {assessments.length === 0 ? (
              <p className="page-subtitle">No assessments published for this course.</p>
            ) : (
              <div style={{ display: 'flex', flexDirection: 'column', gap: '0.65rem' }}>
                {assessments.map((a) => (
                  <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                    <div>
                      <div style={{ fontWeight: 600 }}>{a.title}</div>
                      <div className="page-subtitle">
                        Pass: {a.passingScore}% · {a.questions.length} questions
                      </div>
                    </div>
                    <Link href={`/assessments?assessmentId=${a.id}`} className="btn btn-primary btn-sm">
                      Take Quiz
                    </Link>
                  </div>
                ))}
              </div>
            )}
          </div>

          {manager && (
            <form onSubmit={handleAddModule} className="card form-grid">
              <h3 style={{ fontSize: '1rem', fontWeight: 700 }}>Add Module</h3>
              <input className="input" placeholder="Module title" value={modTitle} onChange={(e) => setModTitle(e.target.value)} required />
              <input className="input" placeholder="Module description" value={modDesc} onChange={(e) => setModDesc(e.target.value)} />
              <button type="submit" className="btn btn-primary btn-sm">Add Module</button>
            </form>
          )}

          {manager && syllabus.length > 0 && (
            <form onSubmit={handleAddLesson} className="card form-grid">
              <h3 style={{ fontSize: '1rem', fontWeight: 700 }}>Add Lesson Content</h3>
              <select className="select" value={targetModuleId} onChange={(e) => setTargetModuleId(Number(e.target.value))}>
                {syllabus.map((m) => (
                  <option key={m.id} value={m.id}>{m.title}</option>
                ))}
              </select>
              <input className="input" placeholder="Lesson title" value={lessonTitle} onChange={(e) => setLessonTitle(e.target.value)} required />
              <select className="select" value={lessonType} onChange={(e) => setLessonType(e.target.value as ContentType)}>
                <option value="ARTICLE">ARTICLE</option>
                <option value="VIDEO">VIDEO</option>
                <option value="DOCUMENT">DOCUMENT</option>
                <option value="SLIDES">SLIDES</option>
              </select>
              <textarea className="textarea" placeholder="Lesson body or summary" value={lessonBody} onChange={(e) => setLessonBody(e.target.value)} />
              <button type="submit" className="btn btn-primary btn-sm">Add Lesson</button>
            </form>
          )}
        </div>
      </div>
    </div>
  );
}
