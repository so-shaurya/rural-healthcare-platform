import { useEffect, useMemo, useState } from 'react';
import { Badge } from './components/Ui';
import { AdminUsersPage } from './pages/AdminUsersPage';
import { AppPage, DashboardPage } from './pages/DashboardPage';
import { EncountersPage } from './pages/EncountersPage';
import { LoginPage } from './pages/LoginPage';
import { PatientsPage } from './pages/PatientsPage';
import { SpecialQueuePage } from './pages/SpecialQueuePage';
import { WorklistKey, WorklistsPage } from './pages/WorklistsPage';
import { WorkspacePage } from './pages/WorkspacePage';
import { tokenStore } from './services/apiClient';
import { healthApi } from './services/healthApi';
import type { User } from './types/api';

const PAGE_TITLES: Record<AppPage, string> = {
  dashboard: 'Operations overview',
  patients: 'Patients & registration',
  encounters: 'Encounters directory',
  worklists: 'Operational worklists',
  queue: 'Special priority queue',
  workspace: 'Clinical workspace',
  admin: 'User administration',
};

export function App() {
  const [user, setUser] = useState<User | null>(null);
  const [checking, setChecking] = useState(true);
  const [page, setPage] = useState<AppPage>('dashboard');
  const [encounterId, setEncounterId] = useState('');
  const [worklistTab, setWorklistTab] = useState<WorklistKey | undefined>(undefined);

  useEffect(() => {
    if (!tokenStore.get()) {
      setChecking(false);
      return;
    }
    healthApi
      .me()
      .then(setUser)
      .catch(() => tokenStore.clear())
      .finally(() => setChecking(false));

    const handleUnauthorized = () => {
      setUser(null);
      setPage('dashboard');
      setEncounterId('');
    };
    window.addEventListener('sih:unauthorized', handleUnauthorized);
    return () => window.removeEventListener('sih:unauthorized', handleUnauthorized);
  }, []);

  const nav = useMemo<{ key: AppPage; label: string }[]>(() => {
    if (!user) return [];
    return [
      { key: 'dashboard', label: 'Overview' },
      { key: 'patients', label: 'Patients' },
      { key: 'encounters', label: 'Encounters' },
      { key: 'worklists', label: 'Worklists' },
      { key: 'queue', label: 'Special queue' },
      { key: 'workspace', label: 'Clinical workspace' },
      ...(user.role === 'ADMIN' ? [{ key: 'admin' as AppPage, label: 'User admin' }] : []),
    ];
  }, [user]);

  if (checking) {
    return <div className="splash">Verifying secure session…</div>;
  }

  if (!user) {
    return (
      <LoginPage
        onLogin={(loggedIn) => {
          setUser(loggedIn);
          setPage('dashboard');
        }}
      />
    );
  }

  function openEncounter(id: string) {
    setEncounterId(id);
    setPage('workspace');
  }

  function logout() {
    tokenStore.clear();
    setUser(null);
    setEncounterId('');
    setPage('dashboard');
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <span>SIH</span>
          <small>CARE OPERATIONS</small>
        </div>
        <nav aria-label="Primary navigation">
          {nav.map((item) => (
            <button
              key={item.key}
              type="button"
              onClick={() => setPage(item.key)}
              className={page === item.key ? 'active' : ''}
            >
              {item.label}
            </button>
          ))}
        </nav>
        <div className="sidebar-foot">
          <span className="role-label">{user.role}</span>
          <strong>{user.name}</strong>
          <span className="sidebar-email">{user.email}</span>
          <button type="button" className="link-button" onClick={logout}>
            Sign out
          </button>
        </div>
      </aside>

      <section className="content">
        <header className="topbar">
          <div>
            <p className="eyebrow">SIH HEALTHCARE PLATFORM</p>
            <h1>{PAGE_TITLES[page]}</h1>
          </div>
          <div className="user-chip">
            <span>{user.name}</span>
            <Badge value={user.role} />
            <button type="button" className="link-dark" onClick={logout}>
              Sign out
            </button>
          </div>
        </header>

        {page === 'dashboard' && (
          <DashboardPage
            user={user}
            onNavigate={(nextPage, opts) => {
              if (opts?.worklist) setWorklistTab(opts.worklist);
              setPage(nextPage);
            }}
          />
        )}
        {page === 'patients' && <PatientsPage user={user} onOpenEncounter={openEncounter} />}
        {page === 'encounters' && <EncountersPage onOpen={openEncounter} />}
        {page === 'worklists' && (
          <WorklistsPage user={user} initialTab={worklistTab} onOpen={openEncounter} />
        )}
        {page === 'queue' && <SpecialQueuePage onOpen={openEncounter} />}
        {page === 'workspace' && <WorkspacePage user={user} initialId={encounterId} />}
        {page === 'admin' && user.role === 'ADMIN' && <AdminUsersPage currentUser={user} />}
      </section>
    </div>
  );
}
