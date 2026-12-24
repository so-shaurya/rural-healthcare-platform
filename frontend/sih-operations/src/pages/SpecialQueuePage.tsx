import { useCallback, useEffect, useState } from 'react';
import { Badge, Button, EmptyState, LoadingBlock, Notice } from '../components/Ui';
import { formatDateTime } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type { SpecialQueueItem } from '../types/api';

export function SpecialQueuePage({ onOpen }: { onOpen: (id: string) => void }) {
  const [items, setItems] = useState<SpecialQueueItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const r = await healthApi.specialQueue();
      setItems(r.queue);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load special queue.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>Special priority queue</h2>
          <p className="muted">
            Waiting P1/P2/P3 cases bypass the normal referral ranking engine and are ordered by priority, then arrival time.
          </p>
        </div>
        <Button tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </div>

      <div className="legend-row">
        <span><Badge value="P1" /> Pregnant + other/private disease</span>
        <span><Badge value="P2" /> Pregnant only</span>
        <span><Badge value="P3" /> Private/sensitive disease</span>
      </div>

      <Notice error={error} />

      {loading ? (
        <LoadingBlock label="Loading priority queue…" />
      ) : items.length === 0 ? (
        <EmptyState title="No waiting special cases" body="Classified SPECIAL encounters appear here ordered by priority." />
      ) : (
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Priority</th>
                <th>Patient ID</th>
                <th>Specialist route</th>
                <th>Queue status</th>
                <th>Arrival</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {items.map((item) => {
                const tier = item.priorityLabel.split(' ')[0] || `P${item.priority}`;
                return (
                  <tr key={item.encounterId}>
                    <td>
                      <Badge value={tier} />
                      <small>{item.priorityLabel}</small>
                    </td>
                    <td>
                      <strong className="mono">{item.patientExternalId}</strong>
                      <small>{item.sex || '—'}</small>
                    </td>
                    <td>{item.specialistRoute}</td>
                    <td>
                      <Badge value={item.queueStatus} />
                    </td>
                    <td>{formatDateTime(item.arrivalAt)}</td>
                    <td className="td-actions">
                      <Button size="sm" tone="secondary" onClick={() => onOpen(item.encounterId)}>
                        Open case
                      </Button>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </main>
  );
}
