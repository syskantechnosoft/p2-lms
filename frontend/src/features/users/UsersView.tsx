'use client';

import React, { useCallback, useEffect, useState } from 'react';
import { getErrorMessage, lmsApi } from '@/lib/api';
import type { Role, User } from '@/types/lms';

export function UsersView() {
  const [users, setUsers] = useState<User[]>([]);
  const [roleFilter, setRoleFilter] = useState<string>('');
  const [search, setSearch] = useState('');
  const [error, setError] = useState('');
  const [message, setMessage] = useState('');

  const [username, setUsername] = useState('');
  const [email, setEmail] = useState('');
  const [fullName, setFullName] = useState('');
  const [password, setPassword] = useState('');
  const [role, setRole] = useState<Role>('LEARNER');
  const [department, setDepartment] = useState('');

  const loadUsers = useCallback(async () => {
    try {
      const list = await lmsApi.listUsers({
        role: roleFilter ? (roleFilter as Role) : undefined,
        search: search || undefined,
      });
      setUsers(list);
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to load users'));
    }
  }, [roleFilter, search]);

  useEffect(() => {
    loadUsers();
  }, [loadUsers]);

  const handleCreate = async (e: React.FormEvent) => {
    e.preventDefault();
    setError('');
    setMessage('');
    try {
      await lmsApi.createUser({ username, email, fullName, password, role, department });
      setUsername('');
      setEmail('');
      setFullName('');
      setPassword('');
      setDepartment('');
      setMessage('User created');
      await loadUsers();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to create user'));
    }
  };

  const handleRoleChange = async (id: number, newRole: Role) => {
    setError('');
    try {
      await lmsApi.updateUserRole(id, newRole);
      await loadUsers();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update role'));
    }
  };

  const handleToggleActive = async (u: User) => {
    setError('');
    try {
      await lmsApi.updateUserStatus(u.id, !u.active);
      await loadUsers();
    } catch (err) {
      setError(getErrorMessage(err, 'Failed to update user status'));
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">User Management</h1>
          <p className="page-subtitle">Create users, assign RBAC roles, and control account status</p>
        </div>
      </div>

      {error && <div className="alert-error" role="alert">{error}</div>}
      {message && <div className="alert-success" role="status">{message}</div>}

      <form onSubmit={handleCreate} className="card form-grid" style={{ marginBottom: '1.25rem' }}>
        <h2 style={{ fontSize: '1.05rem', fontWeight: 700 }}>Provision New User</h2>
        <div className="grid-2">
          <input className="input" placeholder="Username" value={username} onChange={(e) => setUsername(e.target.value)} required />
          <input className="input" type="email" placeholder="Email" value={email} onChange={(e) => setEmail(e.target.value)} required />
          <input className="input" placeholder="Full Name" value={fullName} onChange={(e) => setFullName(e.target.value)} required />
          <input className="input" type="password" placeholder="Password" value={password} onChange={(e) => setPassword(e.target.value)} required />
          <select aria-label="New user role" className="select" value={role} onChange={(e) => setRole(e.target.value as Role)}>
            <option value="LEARNER">LEARNER</option>
            <option value="TRAINER">TRAINER</option>
            <option value="ADMIN">ADMIN</option>
          </select>
          <input className="input" placeholder="Department" value={department} onChange={(e) => setDepartment(e.target.value)} />
        </div>
        <div>
          <button type="submit" className="btn btn-primary">Create User</button>
        </div>
      </form>

      <div className="card" style={{ marginBottom: '1rem', display: 'flex', gap: '0.75rem', flexWrap: 'wrap' }}>
        <input className="input" style={{ flex: 1, minWidth: '200px' }} placeholder="Search users..." value={search} onChange={(e) => setSearch(e.target.value)} />
        <select aria-label="Filter by role" className="select" style={{ width: '180px' }} value={roleFilter} onChange={(e) => setRoleFilter(e.target.value)}>
          <option value="">All Roles</option>
          <option value="ADMIN">ADMIN</option>
          <option value="TRAINER">TRAINER</option>
          <option value="LEARNER">LEARNER</option>
        </select>
        <button type="button" className="btn btn-secondary" onClick={loadUsers}>Apply</button>
      </div>

      <div className="card table-wrap">
        <table>
          <thead>
            <tr>
              <th>User</th>
              <th>Email</th>
              <th>Role</th>
              <th>Status</th>
              <th>Actions</th>
            </tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id}>
                <td><strong>{u.fullName}</strong> (@{u.username})</td>
                <td>{u.email}</td>
                <td>
                  <select
                    aria-label={`Role for ${u.username}`}
                    className="select"
                    value={u.role}
                    onChange={(e) => handleRoleChange(u.id, e.target.value as Role)}
                  >
                    <option value="ADMIN">ADMIN</option>
                    <option value="TRAINER">TRAINER</option>
                    <option value="LEARNER">LEARNER</option>
                  </select>
                </td>
                <td>
                  <span className={`badge ${u.active ? 'badge-success' : 'badge-danger'}`}>
                    {u.active ? 'ACTIVE' : 'INACTIVE'}
                  </span>
                </td>
                <td>
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => handleToggleActive(u)}>
                    {u.active ? 'Deactivate' : 'Activate'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
