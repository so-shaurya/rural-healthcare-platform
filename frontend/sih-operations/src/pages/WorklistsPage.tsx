import { useCallback, useEffect, useMemo, useState } from 'react';
import { Badge, Button, EmptyState, LoadingBlock, Notice, Pagination } from '../components/Ui';
import { formatDateTime } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type { Encounter, PageResponse, Role, User } from '../types/api';

export type WorklistKey = 'triage' | 'condition' | 'doctor-review' | 'referral';

const WORKLIST_META: { key: WorklistKey; label: string; description: string; roles: Role[] }[] = [
  {
    key: 'triage',
    label: 'Awaiting triage',
    description: 'NORMAL encounters in REGISTERED state ready for frozen triage inference.',
    roles: ['ASHA', 'ADMIN'],
  },
  {
    key: 'condition',
    label: 'Awaiting condition',
    description: 'Triaged NORMAL encounters awaiting symptom and suspected-condition entry.',
    roles: ['ASHA', 'ADMIN'],
  },
  {
    key: 'doctor-review',
    label: 'Awaiting doctor review',
    description: 'NORMAL encounters with both triage and condition saved, ready for doctor decision.',
    roles: ['DOCTOR', 'ADMIN'],
  },
  {
    key: 'referral',
    label: 'Awaiting referral',
    description: 'Doctor-reviewed NORMAL encounters requiring facility referral ranking.',
    roles: ['DOCTOR', 'ADMIN'],
  },
];

export function WorklistsPage({
  user,
  initialTab,
  onOpen,
}: {
  user: User;
  initialTab?: WorklistKey;
  onOpen: (id: string) => void;
}) {
  const availableTabs = useMemo(
    () => WORKLIST_META.filter((w) => w.roles.includes(user.role)),
    [user.role],
  );
  const [active, setActive] = useState<WorklistKey>(() => {
    if (initialTab && availableTabs.some((t) => t.key === initialTab)) return initialTab;
    return availableTabs[0]?.key ?? 'triage';
  });
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<Encounter> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    if (initialTab && availableTabs.some((t) => t.key === initialTab)) {
      setActive(initialTab);
      setPage(0);
    }
  }, [initialTab, availableTabs]);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const fetcher =
        active === 'triage'
          ? healthApi.worklistTriage
          : active === 'condition'
            ? healthApi.worklistCondition
            : active === 'doctor-review'
              ? healthApi.worklistDoctorReview
              : healthApi.worklistReferral;
      setData(await fetcher(page, 15));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load worklist.');
    } finally {
      setLoading(false);
    }
  }, [active, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const currentMeta = availableTabs.find((t) => t.key === active);

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>Operational worklists</h2>
          <p className="muted">{currentMeta?.description || 'Active queues filtered to your role permissions.'}</p>
        </div>
        <Button tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </div>

      <div className="tabs" role="tablist">
        {availableTabs.map((tab) => (
          <button
            key={tab.key}
            role="tab"
            aria-selected={active === tab.key}
            className={active === tab.key ? 'active' : ''}
            onClick={() => {
              setActive(tab.key);
              setPage(0);
            }}
          >
            {tab.label}
          </button>
        ))}
      </div>

      <Notice error={error} />

      {loading ? (
        <LoadingBlock label="Loading worklist…" />
      ) : data && data.content.length === 0 ? (
        <EmptyState title="Queue is clear" body="No encounters are currently waiting in this stage." />
      ) : (
        data && (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Patient ID</th>
                    <th>Status</th>
                    <th>Village</th>
                    <th>Arrival</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((enc) => (
                    <tr key={enc.id}>
                      <td>
                        <strong className="mono">{enc.patientExternalId}</strong>
                        <small className="mono">{enc.id.slice(0, 8)}…</small>
                      </td>
                      <td>
                        <Badge value={enc.status} />
                      </td>
                      <td>{enc.villageId || '—'}</td>
                      <td>{formatDateTime(enc.arrivalAt)}</td>
                      <td className="td-actions">
                        <Button size="sm" onClick={() => onOpen(enc.id)}>
                          Process case
                        </Button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <Pagination
              page={data.page}
              totalPages={data.totalPages}
              totalElements={data.totalElements}
              onChange={setPage}
            />
          </>
        )
      )}
    </main>
  );
}
