import { FormEvent, useCallback, useEffect, useState } from 'react';
import { Badge, Button, EmptyState, LoadingBlock, Notice, Pagination } from '../components/Ui';
import { formatDateTime } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type { PageResponse, Role, User, UserAdmin } from '../types/api';

export function AdminUsersPage({ currentUser }: { currentUser: User }) {
  const [searchInput, setSearchInput] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<UserAdmin> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [notice, setNotice] = useState('');
  const [busyId, setBusyId] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setData(await healthApi.listUsers(search, page, 15));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load users.');
    } finally {
      setLoading(false);
    }
  }, [search, page]);

  useEffect(() => {
    void load();
  }, [load]);

  function onSearch(e: FormEvent) {
    e.preventDefault();
    setPage(0);
    setSearch(searchInput.trim());
  }

  async function updateUser(u: UserAdmin, role: Role, enabled: boolean) {
    setError('');
    setNotice('');
    setBusyId(u.id);
    try {
      const updated = await healthApi.updateUser(u.id, role, enabled);
      setNotice(`Updated ${updated.email} (${updated.role}, ${updated.enabled ? 'Enabled' : 'Disabled'}).`);
      await load();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to update user.');
    } finally {
      setBusyId(null);
    }
  }

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>User administration</h2>
          <p className="muted">
            Manage account roles and enabled states. Administrators cannot disable or demote their own account.
          </p>
        </div>
        <Button tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </div>

      <section className="toolbar">
        <form onSubmit={onSearch} className="search-form">
          <input
            type="search"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search by name or email…"
            aria-label="Search users"
          />
          <Button type="submit" size="sm">
            Search
          </Button>
          {search && (
            <Button
              type="button"
              tone="secondary"
              size="sm"
              onClick={() => {
                setSearchInput('');
                setSearch('');
                setPage(0);
              }}
            >
              Clear
            </Button>
          )}
        </form>
      </section>

      <Notice error={error} success={notice} />

      {loading ? (
        <LoadingBlock label="Loading users…" />
      ) : data && data.content.length === 0 ? (
        <EmptyState title="No users found" body="Try a different search term." />
      ) : (
        data && (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Name / Email</th>
                    <th>Role</th>
                    <th>Status</th>
                    <th>Created</th>
                    <th>Controls</th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((u) => {
                    const isSelf = u.id === currentUser.id;
                    const busy = busyId === u.id;
                    return (
                      <tr key={u.id}>
                        <td>
                          <strong>
                            {u.name} {isSelf && <span className="muted">(you)</span>}
                          </strong>
                          <small>{u.email}</small>
                        </td>
                        <td>
                          <select
                            aria-label={`Role for ${u.email}`}
                            value={u.role}
                            disabled={busy || isSelf}
                            onChange={(e) => void updateUser(u, e.target.value as Role, u.enabled)}
                            className="compact-select"
                          >
                            <option value="ASHA">ASHA</option>
                            <option value="DOCTOR">DOCTOR</option>
                            <option value="ADMIN">ADMIN</option>
                          </select>
                        </td>
                        <td>
                          <Badge value={u.enabled ? 'ENABLED' : 'DISABLED'} />
                        </td>
                        <td>{formatDateTime(u.createdAt)}</td>
                        <td className="td-actions">
                          <Button
                            size="sm"
                            tone={u.enabled ? 'danger' : 'secondary'}
                            disabled={busy || isSelf}
                            onClick={() => void updateUser(u, u.role, !u.enabled)}
                          >
                            {u.enabled ? 'Disable' : 'Enable'}
                          </Button>
                        </td>
                      </tr>
                    );
                  })}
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
