import { useEffect, useState } from 'react';
import { Button, LoadingBlock, Notice } from '../components/Ui';
import { healthApi } from '../services/healthApi';
import type { DashboardSummary, Role, User } from '../types/api';

export type AppPage = 'dashboard' | 'patients' | 'encounters' | 'worklists' | 'queue' | 'workspace' | 'admin';

const hasRole = (user: User, roles: Role[]) => roles.includes(user.role);

export function DashboardPage({
  user,
  onNavigate,
}: {
  user: User;
  onNavigate: (page: AppPage, opts?: { worklist?: 'triage' | 'condition' | 'doctor-review' | 'referral' }) => void;
}) {
  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  async function load() {
    setLoading(true);
    setError('');
    try {
      setSummary(await healthApi.dashboard());
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load dashboard metrics.');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    void load();
  }, []);

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>
            {user.role === 'ADMIN'
              ? 'Administration & operations summary'
              : user.role === 'DOCTOR'
                ? 'Clinical review summary'
                : 'Field operations summary'}
          </h2>
          <p className="muted">Live counts calculated directly from persisted database records.</p>
        </div>
        <Button tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </div>

      <Notice error={error} />

      {loading && !summary ? (
        <LoadingBlock label="Loading live dashboard metrics…" />
      ) : (
        summary && (
          <>
            <section className="kpi-grid" aria-label="Operational metrics">
              <KpiCard label="Total patients" value={summary.patients} onClick={() => onNavigate('patients')} />
              <KpiCard label="Total encounters" value={summary.encounters} onClick={() => onNavigate('encounters')} />
              <KpiCard
                label="Awaiting triage"
                value={summary.awaitingTriage}
                accent={summary.awaitingTriage > 0 ? 'teal' : undefined}
                onClick={
                  hasRole(user, ['ASHA', 'ADMIN'])
                    ? () => onNavigate('worklists', { worklist: 'triage' })
                    : undefined
                }
              />
              <KpiCard
                label="Awaiting condition"
                value={summary.awaitingCondition}
                onClick={
                  hasRole(user, ['ASHA', 'ADMIN'])
                    ? () => onNavigate('worklists', { worklist: 'condition' })
                    : undefined
                }
              />
              <KpiCard
                label="Awaiting doctor review"
                value={summary.awaitingDoctorReview}
                accent={summary.awaitingDoctorReview > 0 ? 'amber' : undefined}
                onClick={
                  hasRole(user, ['DOCTOR', 'ADMIN'])
                    ? () => onNavigate('worklists', { worklist: 'doctor-review' })
                    : undefined
                }
              />
              <KpiCard
                label="Awaiting referral"
                value={summary.awaitingReferral}
                onClick={
                  hasRole(user, ['DOCTOR', 'ADMIN'])
                    ? () => onNavigate('worklists', { worklist: 'referral' })
                    : undefined
                }
              />
              <KpiCard
                label="Special queue (waiting)"
                value={summary.specialQueue}
                accent={summary.specialQueue > 0 ? 'red' : undefined}
                onClick={() => onNavigate('queue')}
              />
              <KpiCard label="In treatment" value={summary.activeTreatment} />
              <KpiCard label="Closed cases" value={summary.closed} accent="green" />
            </section>

            <section className="action-grid">
              {hasRole(user, ['ASHA', 'ADMIN']) && (
                <ActionCard
                  title="Register patient & start encounter"
                  body="Search existing records or register a new patient, then open a NORMAL or SPECIAL encounter."
                  action="Open patients"
                  onClick={() => onNavigate('patients')}
                />
              )}
              <ActionCard
                title="Operational worklists"
                body="Work through cases pending triage, condition entry, doctor review, or referral ranking."
                action="Open worklists"
                onClick={() => onNavigate('worklists')}
              />
              <ActionCard
                title="Special priority queue"
                body="Monitor waiting P1, P2, and P3 maternal and sensitive-care cases ordered by priority and arrival."
                action="Open special queue"
                onClick={() => onNavigate('queue')}
              />
              <ActionCard
                title="All encounters"
                body="Browse and filter persisted encounters by workflow type and clinical status."
                action="Browse encounters"
                onClick={() => onNavigate('encounters')}
              />
              {hasRole(user, ['ADMIN']) && (
                <ActionCard
                  title="User administration"
                  body="Search accounts, adjust ASHA/DOCTOR/ADMIN roles, and enable or disable staff access."
                  action="Manage users"
                  onClick={() => onNavigate('admin')}
                />
              )}
            </section>
          </>
        )
      )}
    </main>
  );
}

function KpiCard({
  label,
  value,
  accent,
  onClick,
}: {
  label: string;
  value: number;
  accent?: 'teal' | 'amber' | 'red' | 'green';
  onClick?: () => void;
}) {
  const interactive = Boolean(onClick);
  return (
    <div
      className={`kpi-card ${accent ?? ''} ${interactive ? 'clickable' : ''}`.trim()}
      onClick={onClick}
      role={interactive ? 'button' : undefined}
      tabIndex={interactive ? 0 : undefined}
      onKeyDown={
        interactive
          ? (e) => {
              if (e.key === 'Enter' || e.key === ' ') {
                e.preventDefault();
                onClick?.();
              }
            }
          : undefined
      }
    >
      <span className="kpi-label">{label}</span>
      <strong className="kpi-value">{value}</strong>
    </div>
  );
}

function ActionCard({
  title,
  body,
  action,
  onClick,
}: {
  title: string;
  body: string;
  action: string;
  onClick: () => void;
}) {
  return (
    <article className="card action">
      <h3>{title}</h3>
      <p>{body}</p>
      <Button tone="secondary" size="sm" onClick={onClick}>
        {action}
      </Button>
    </article>
  );
}
