'use client';

import React from 'react';
import Link from 'next/link';
import { usePathname, useRouter } from 'next/navigation';
import { useAuth } from '@/context/AuthContext';
import { hasRole, NAV_ITEMS } from '@/lib/rbac';

export function AppShell({ children }: { children: React.ReactNode }) {
  const { user, logout } = useAuth();
  const pathname = usePathname();
  const router = useRouter();

  const visibleNav = NAV_ITEMS.filter((item) => hasRole(user?.role, item.roles));
  const envLabel = process.env.NEXT_PUBLIC_APP_ENV || 'dev';

  const handleLogout = async () => {
    await logout();
    router.push('/login');
  };

  return (
    <div className="shell">
      <aside className="sidebar" aria-label="Main navigation">
        <div className="brand">
          <span className="brand-badge">LMS</span>
          <span>Enterprise LMS</span>
        </div>

        <nav className="nav-list">
          {visibleNav.map((item) => {
            const active = pathname === item.href || pathname.startsWith(`${item.href}/`);
            return (
              <Link
                key={item.href}
                href={item.href}
                className={`nav-link${active ? ' active' : ''}`}
              >
                {item.label}
              </Link>
            );
          })}
        </nav>

        <div style={{ fontSize: '0.78rem', color: '#94a3b8', padding: '0 0.5rem' }}>
          Environment: <strong>{envLabel.toUpperCase()}</strong>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div>
            <span className="badge">{user?.role ?? 'GUEST'}</span>
            <span style={{ marginLeft: '0.65rem', fontWeight: 600 }}>
              {user?.fullName ?? 'Guest'}
            </span>
          </div>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.75rem' }}>
            <a
              href="http://localhost:8080/swagger-ui.html"
              target="_blank"
              rel="noreferrer"
              className="btn btn-secondary btn-sm"
            >
              Swagger API
            </a>
            <button type="button" onClick={handleLogout} className="btn btn-secondary btn-sm">
              Sign Out
            </button>
          </div>
        </header>

        <main className="content-wrap">{children}</main>
      </div>
    </div>
  );
}
