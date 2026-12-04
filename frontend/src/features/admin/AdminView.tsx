'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { getErrorMessage, lmsApi } from '@/lib/api';
import { StatCard } from '@/components/StatCard';
import type { AdminDashboard, AuditLog, SystemSetting } from '@/types/lms';

export function AdminView() {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [logs, setLogs] = useState<AuditLog[]>([]);
  const [settings, setSettings] = useState<SystemSetting[]>([]);
  const [settingKey, setSettingKey] = useState('');
  const [settingValue, setSettingValue] = useState('');
  const [settingDesc, setSettingDesc] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const loadAdminData = useCallback(async () => {
    try {
      const [dash, audit, cfg] = await Promise.all([
        lmsApi.adminDashboard(),
        lmsApi.adminAuditLogs(),
        lmsApi.adminSettings(),
      ]);
      setDashboard(dash);
      setLogs(audit);
      setSettings(cfg);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load administration data'));
    }
  }, []);

  useEffect(() => {
    loadAdminData();
  }, [loadAdminData]);

  const handleSaveSetting = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await lmsApi.upsertSetting(settingKey, settingValue, settingDesc);
      setSettingKey('');
      setSettingValue('');
      setSettingDesc('');
      setMessage('System setting saved');
      await loadAdminData();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to save setting'));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">System Administration</h1>
          <p className="page-subtitle">Environment telemetry, configuration settings, and security audit trail</p>
        </div>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}
      {message && <div className="alert-success" role="status">{message}</div>}

      {dashboard && (
        <div className="grid-cards">
          <StatCard label="Active Profile" value={dashboard.activeProfile} hint={`DB: ${dashboard.databaseProduct}`} />
          <StatCard label="Users" value={dashboard.totalUsers} hint={`${dashboard.activeUsers} active`} />
          <StatCard label="Assessments" value={dashboard.totalAssessments} />
          <StatCard label="Audit Events" value={dashboard.totalAuditLogs} />
        </div>
      )}

      <div className="grid-2" style={{ marginBottom: '1.25rem' }}>
        <form onSubmit={handleSaveSetting} className="card form-grid">
          <h2 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Update System Setting</h2>
          <input className="input" placeholder="Setting key (e.g. site.name)" value={settingKey} onChange={(e) => setSettingKey(e.target.value)} required />
          <input className="input" placeholder="Setting value" value={settingValue} onChange={(e) => setSettingValue(e.target.value)} required />
          <input className="input" placeholder="Description" value={settingDesc} onChange={(e) => setSettingDesc(e.target.value)} />
          <button type="submit" className="btn btn-primary btn-sm">Save Setting</button>
        </form>

        <div className="card table-wrap">
          <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>Active Settings</h2>
          <table>
            <thead>
              <tr>
                <th>Key</th>
                <th>Value</th>
              </tr>
            </thead>
            <tbody>
              {settings.map((s) => (
                <tr key={s.id}>
                  <td><code>{s.settingKey}</code></td>
                  <td>{s.settingValue}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card table-wrap">
        <h2 style={{ fontSize: '1.05rem', fontWeight: 700, marginBottom: '0.75rem' }}>Recent Audit Logs</h2>
        <table>
          <thead>
            <tr>
              <th>Actor</th>
              <th>Role</th>
              <th>Action</th>
              <th>Resource</th>
              <th>Details</th>
            </tr>
          </thead>
          <tbody>
            {logs.slice(0, 20).map((log) => (
              <tr key={log.id}>
                <td>{log.actorUsername}</td>
                <td><span className="badge">{log.actorRole}</span></td>
                <td><code>{log.action}</code></td>
                <td>{log.resourceType} #{log.resourceId}</td>
                <td>{log.details}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
