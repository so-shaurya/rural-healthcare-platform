import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, EmptyState, LoadingBlock, Notice, Pagination } from '../components/Ui';
import { ALL_CASE_STATUSES, formatDateTime, formatStatus } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type { CaseStatus, Encounter, Flow, PageResponse } from '../types/api';

export function EncountersPage({ onOpen }: { onOpen: (id: string) => void }) {
  const [flow, setFlow] = useState<Flow | ''>('');
  const [status, setStatus] = useState<CaseStatus | ''>('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<Encounter> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setData(await healthApi.listEncounters({ flow, status, page, size: 15 }));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load encounters.');
    } finally {
      setLoading(false);
    }
  }, [flow, status, page]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>Encounters</h2>
          <p className="muted">Filter persisted clinical encounters by workflow type and status.</p>
        </div>
        <Button tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </div>

      <section className="toolbar">
        <div className="filter-group">
          <label className="inline-filter">
            <span>Flow</span>
            <select
              value={flow}
              onChange={(e) => {
                setFlow(e.target.value as Flow | '');
                setPage(0);
              }}
            >
              <option value="">All flows</option>
              <option value="NORMAL">NORMAL</option>
              <option value="SPECIAL">SPECIAL</option>
            </select>
          </label>
          <label className="inline-filter">
            <span>Status</span>
            <select
              value={status}
              onChange={(e) => {
                setStatus(e.target.value as CaseStatus | '');
                setPage(0);
              }}
            >
              <option value="">All statuses</option>
              {ALL_CASE_STATUSES.map((s) => (
                <option key={s} value={s}>
                  {formatStatus(s)}
                </option>
              ))}
            </select>
          </label>
          {(flow || status) && (
            <Button
              tone="secondary"
              size="sm"
              onClick={() => {
                setFlow('');
                setStatus('');
                setPage(0);
              }}
            >
              Clear filters
            </Button>
          )}
        </div>
      </section>

      <Notice error={error} />

      {loading ? (
        <LoadingBlock label="Loading encounters…" />
      ) : data && data.content.length === 0 ? (
        <EmptyState title="No matching encounters" body="Adjust the flow/status filters or create a new encounter." />
      ) : (
        data && (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Patient ID</th>
                    <th>Flow</th>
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
                        <Badge value={enc.patientFlow} />
                      </td>
                      <td>
                        <Badge value={enc.status} />
                      </td>
                      <td>{enc.villageId || '—'}</td>
                      <td>{formatDateTime(enc.arrivalAt)}</td>
                      <td className="td-actions">
                        <Button size="sm" tone="secondary" onClick={() => onOpen(enc.id)}>
                          Open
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
