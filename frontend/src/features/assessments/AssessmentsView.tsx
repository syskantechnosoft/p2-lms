'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { useAuth } from '@/context/AuthContext';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { canManageCourses } from '@/lib/rbac';
import type { Assessment, Attempt, Course } from '@/types/lms';

export function AssessmentsView({ initialAssessmentId }: { initialAssessmentId?: number }) {
  const { user } = useAuth();
  const [courses, setCourses] = useState<Course[]>([]);
  const [selectedCourseId, setSelectedCourseId] = useState<number>(0);
  const [assessments, setAssessments] = useState<Assessment[]>([]);
  const [activeAssessment, setActiveAssessment] = useState<Assessment | null>(null);
  const [answers, setAnswers] = useState<Record<number, string>>({});
  const [latestAttempt, setLatestAttempt] = useState<Attempt | null>(null);
  const [myAttempts, setMyAttempts] = useState<Attempt[]>([]);
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  // Create quiz state for ADMIN/TRAINER
  const [quizTitle, setQuizTitle] = useState('');
  const [prompt, setPrompt] = useState('');
  const [optionA, setOptionA] = useState('');
  const [optionB, setOptionB] = useState('');
  const [optionC, setOptionC] = useState('');
  const [optionD, setOptionD] = useState('');
  const [correctOption, setCorrectOption] = useState('A');

  const loadBase = useCallback(async () => {
    try {
      const [courseList, attemptList] = await Promise.all([
        lmsApi.listCourses(),
        lmsApi.myAttempts(),
      ]);
      setCourses(courseList);
      setMyAttempts(attemptList);
      if (courseList.length > 0) {
        const cid = courseList[0].id;
        setSelectedCourseId(cid);
        setAssessments(await lmsApi.listCourseAssessments(cid));
      }
      if (initialAssessmentId) {
        setActiveAssessment(await lmsApi.getAssessment(initialAssessmentId));
      }
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load assessments'));
    }
  }, [initialAssessmentId]);

  useEffect(() => {
    loadBase();
  }, [loadBase]);

  const handleCourseChange = async (cid: number) => {
    setSelectedCourseId(cid);
    setActiveAssessment(null);
    setLatestAttempt(null);
    try {
      setAssessments(await lmsApi.listCourseAssessments(cid));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load course assessments'));
    }
  };

  const handleSubmitQuiz = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!activeAssessment) return;
    setError('');
    try {
      const result = await lmsApi.submitAssessment(activeAssessment.id, answers);
      setLatestAttempt(result);
      setMyAttempts(await lmsApi.myAttempts());
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to submit assessment'));
    }
  };

  const handleCreateQuiz = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!selectedCourseId) return;
    setError('');
    setMessage('');
    try {
      await lmsApi.createAssessment({
        courseId: selectedCourseId,
        title: quizTitle,
        description: 'Created from Assessments workspace',
        passingScore: 70,
        timeLimitMinutes: 20,
        published: true,
        questions: [
          {
            prompt,
            optionA,
            optionB,
            optionC,
            optionD,
            correctOption,
            points: 100,
          },
        ],
      });
      setQuizTitle('');
      setPrompt('');
      setOptionA('');
      setOptionB('');
      setOptionC('');
      setOptionD('');
      setMessage('Assessment created');
      setAssessments(await lmsApi.listCourseAssessments(selectedCourseId));
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to create assessment'));
    }
  };

  const manager = canManageCourses(user?.role);

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Assessments & Grading</h1>
          <p className="page-subtitle">Take course quizzes with instant auto-grading and review attempts</p>
        </div>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}
      {message && <div className="alert-success" role="status">{message}</div>}

      <div className="grid-2">
        <div className="card">
          <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>Select Course & Quiz</h2>
          <div className="field" style={{ marginBottom: '0.9rem' }}>
            <label htmlFor="assess-course">Course</label>
            <select
              id="assess-course"
              className="select"
              value={selectedCourseId}
              onChange={(e) => handleCourseChange(Number(e.target.value))}
            >
              {courses.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.code} · {c.title}
                </option>
              ))}
            </select>
          </div>

          {assessments.length === 0 ? (
            <p className="page-subtitle">No assessments available for this course.</p>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: '0.6rem' }}>
              {assessments.map((a) => (
                <div key={a.id} style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', padding: '0.65rem', background: 'var(--surface-muted)', borderRadius: '8px' }}>
                  <div>
                    <div style={{ fontWeight: 600 }}>{a.title}</div>
                    <div className="page-subtitle">Passing: {a.passingScore}% · {a.questions.length} Qs</div>
                  </div>
                  <button
                    type="button"
                    className="btn btn-primary btn-sm"
                    onClick={() => {
                      setActiveAssessment(a);
                      setAnswers({});
                      setLatestAttempt(null);
                    }}
                  >
                    Start
                  </button>
                </div>
              ))}
            </div>
          )}

          {manager && selectedCourseId > 0 && (
            <form onSubmit={handleCreateQuiz} className="form-grid" style={{ marginTop: '1.25rem', paddingTop: '1rem', borderTop: '1px solid var(--border)' }}>
              <h3 style={{ fontSize: '0.98rem', fontWeight: 700 }}>Create Assessment</h3>
              <input className="input" placeholder="Quiz title" value={quizTitle} onChange={(e) => setQuizTitle(e.target.value)} required />
              <input className="input" placeholder="Question prompt" value={prompt} onChange={(e) => setPrompt(e.target.value)} required />
              <div className="grid-2">
                <input className="input" placeholder="Option A" value={optionA} onChange={(e) => setOptionA(e.target.value)} required />
                <input className="input" placeholder="Option B" value={optionB} onChange={(e) => setOptionB(e.target.value)} required />
                <input className="input" placeholder="Option C" value={optionC} onChange={(e) => setOptionC(e.target.value)} required />
                <input className="input" placeholder="Option D" value={optionD} onChange={(e) => setOptionD(e.target.value)} required />
              </div>
              <select className="select" value={correctOption} onChange={(e) => setCorrectOption(e.target.value)}>
                <option value="A">Correct: A</option>
                <option value="B">Correct: B</option>
                <option value="C">Correct: C</option>
                <option value="D">Correct: D</option>
              </select>
              <button type="submit" className="btn btn-secondary btn-sm">Publish Quiz</button>
            </form>
          )}
        </div>

        <div className="card">
          {activeAssessment ? (
            <form onSubmit={handleSubmitQuiz} className="form-grid">
              <h2 style={{ fontSize: '1.1rem', fontWeight: 700 }}>{activeAssessment.title}</h2>
              {latestAttempt && (
                <div className={latestAttempt.passed ? 'alert-success' : 'alert-error'} role="status">
                  Score: <strong>{latestAttempt.scorePercent}%</strong> ({latestAttempt.earnedPoints}/{latestAttempt.totalPoints} pts) —{' '}
                  <strong>{latestAttempt.passed ? 'PASSED' : 'FAILED'}</strong>
                </div>
              )}
              {activeAssessment.questions.map((q, idx) => (
                <div key={q.id} style={{ border: '1px solid var(--border)', borderRadius: '8px', padding: '0.8rem' }}>
                  <div style={{ fontWeight: 600, marginBottom: '0.5rem' }}>
                    {idx + 1}. {q.prompt} ({q.points} pts)
                  </div>
                  {(['A', 'B', 'C', 'D'] as const).map((opt) => {
                    const labelText = q[`option${opt}`];
                    return (
                      <label key={opt} style={{ display: 'flex', gap: '0.5rem', alignItems: 'center', marginBottom: '0.3rem', fontSize: '0.9rem', cursor: 'pointer' }}>
                        <input
                          type="radio"
                          name={`q-${q.id}`}
                          value={opt}
                          checked={answers[q.id] === opt}
                          onChange={() => setAnswers((prev) => ({ ...prev, [q.id]: opt }))}
                        />
                        <span>{opt}. {labelText}</span>
                      </label>
                    );
                  })}
                </div>
              ))}
              <button type="submit" className="btn btn-primary">Submit Assessment</button>
            </form>
          ) : (
            <div>
              <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>My Attempt History</h2>
              {myAttempts.length === 0 ? (
                <p className="page-subtitle">Select an assessment to start, or view your graded attempts here.</p>
              ) : (
                <table>
                  <thead>
                    <tr>
                      <th>Assessment</th>
                      <th>Score</th>
                      <th>Result</th>
                    </tr>
                  </thead>
                  <tbody>
                    {myAttempts.map((at) => (
                      <tr key={at.id}>
                        <td>{at.assessmentTitle}</td>
                        <td>{at.scorePercent}%</td>
                        <td>
                          <span className={`badge ${at.passed ? 'badge-success' : 'badge-danger'}`}>
                            {at.passed ? 'PASSED' : 'FAILED'}
                          </span>
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
