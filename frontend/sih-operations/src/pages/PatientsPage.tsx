import React, { FormEvent, useCallback, useEffect, useState } from 'react';
import {
  Badge,
  Button,
  EmptyState,
  Field,
  LoadingBlock,
  Notice,
  Pagination,
  PatientSummary,
} from '../components/Ui';
import { formatDateTime } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type { Encounter, Flow, PageResponse, Patient, Sex, User } from '../types/api';

export function PatientsPage({
  user,
  onOpenEncounter,
}: {
  user: User;
  onOpenEncounter: (encounterId: string) => void;
}) {
  const canCreate = user.role === 'ASHA' || user.role === 'ADMIN';
  const [searchInput, setSearchInput] = useState('');
  const [search, setSearch] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PageResponse<Patient> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [selectedPatient, setSelectedPatient] = useState<Patient | null>(null);
  const [createdEncounter, setCreatedEncounter] = useState<Encounter | null>(null);
  const [actionMsg, setActionMsg] = useState('');
  const [actionErr, setActionErr] = useState('');
  const [busyPatient, setBusyPatient] = useState(false);
  const [busyEncounter, setBusyEncounter] = useState(false);
  const [showRegister, setShowRegister] = useState(canCreate);

  const load = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      setData(await healthApi.listPatients(search, page, 12));
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to load patients.');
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

  async function handleCreatePatient(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    setActionErr('');
    setActionMsg('');
    setBusyPatient(true);
    const formEl = e.currentTarget;
    const f = new FormData(formEl);
    const ageVal = String(f.get('age') || '').trim();
    try {
      const patient = await healthApi.createPatient({
        externalId: String(f.get('externalId')).trim(),
        fullName: String(f.get('fullName')).trim(),
        age: ageVal ? Number(ageVal) : null,
        sex: (String(f.get('sex')) || null) as Sex | null,
        phone: String(f.get('phone') || '').trim() || null,
        villageId: String(f.get('villageId') || '').trim() || null,
      });
      setSelectedPatient(patient);
      setCreatedEncounter(null);
      setActionMsg(`Patient ${patient.externalId} registered. Start an encounter to begin care.`);
      formEl.reset();
      setPage(0);
      await load();
    } catch (err) {
      setActionErr(err instanceof Error ? err.message : 'Unable to register patient.');
    } finally {
      setBusyPatient(false);
    }
  }

  async function handleCreateEncounter(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!selectedPatient) return;
    setActionErr('');
    setActionMsg('');
    setBusyEncounter(true);
    const f = new FormData(e.currentTarget);
    try {
      const flow = String(f.get('patientFlow')) as Flow;
      const villageId = String(f.get('villageId') || '').trim();
      const encounter = await healthApi.createEncounter(selectedPatient.externalId, flow, villageId);
      setCreatedEncounter(encounter);
      setActionMsg(`${flow} encounter created for ${selectedPatient.fullName}.`);
    } catch (err) {
      setActionErr(err instanceof Error ? err.message : 'Unable to create encounter.');
    } finally {
      setBusyEncounter(false);
    }
  }

  return (
    <main className="page">
      <div className="section-head">
        <div>
          <h2>Patients</h2>
          <p className="muted">Search registered patients, register new records, and launch clinical encounters.</p>
        </div>
        {canCreate && (
          <Button tone={showRegister ? 'secondary' : 'primary'} size="sm" onClick={() => setShowRegister((v) => !v)}>
            {showRegister ? 'Hide registration form' : 'Register patient'}
          </Button>
        )}
      </div>

      {canCreate && (showRegister || selectedPatient) && (
        <section className="split mb-lg">
          {showRegister && (
            <div className="card">
              <h3>Register new patient</h3>
              <form onSubmit={handleCreatePatient} className="form-grid">
                <Field label="External patient ID" hint="Unique clinic/field identifier">
                  <input name="externalId" placeholder="e.g. PAT-2026-001" required />
                </Field>
                <Field label="Full name">
                  <input name="fullName" placeholder="Patient full name" required />
                </Field>
                <Field label="Age">
                  <input name="age" type="number" min="0" max="130" placeholder="Years" />
                </Field>
                <Field label="Sex">
                  <select name="sex" required defaultValue="">
                    <option value="">Select sex</option>
                    <option value="FEMALE">Female</option>
                    <option value="MALE">Male</option>
                    <option value="OTHER">Other</option>
                  </select>
                </Field>
                <Field label="Phone">
                  <input name="phone" placeholder="Optional contact number" />
                </Field>
                <Field label="Village ID" hint="Example: VIL001 – VIL180">
                  <input name="villageId" placeholder="e.g. VIL001" />
                </Field>
                <div className="form-span">
                  <Button disabled={busyPatient}>{busyPatient ? 'Registering…' : 'Create patient'}</Button>
                </div>
              </form>
            </div>
          )}

          <div className="card">
            <h3>Start encounter</h3>
            {selectedPatient ? (
              <>
                <PatientSummary patient={selectedPatient} />
                <form onSubmit={handleCreateEncounter}>
                  <Field label="Workflow type">
                    <select name="patientFlow" defaultValue="NORMAL">
                      <option value="NORMAL">NORMAL — Triage, condition, doctor review &amp; referral</option>
                      <option value="SPECIAL">SPECIAL — P1/P2/P3 maternal or sensitive priority queue</option>
                    </select>
                  </Field>
                  <Field label="Encounter village ID" hint="Required for NORMAL referral distance ranking.">
                    <input
                      key={selectedPatient.id}
                      name="villageId"
                      defaultValue={selectedPatient.villageId || ''}
                      placeholder="e.g. VIL001"
                    />
                  </Field>
                  <div className="button-row">
                    <Button disabled={busyEncounter}>
                      {busyEncounter ? 'Creating…' : 'Create encounter'}
                    </Button>
                    <Button
                      type="button"
                      tone="secondary"
                      onClick={() => {
                        setSelectedPatient(null);
                        setCreatedEncounter(null);
                      }}
                    >
                      Clear
                    </Button>
                  </div>
                </form>
                {createdEncounter && (
                  <div className="completion">
                    <div className="inline-row">
                      <Badge value={createdEncounter.patientFlow} />
                      <Badge value={createdEncounter.status} />
                    </div>
                    <code className="mono-block">{createdEncounter.id}</code>
                    <Button tone="secondary" size="sm" onClick={() => onOpenEncounter(createdEncounter.id)}>
                      Open clinical workspace
                    </Button>
                  </div>
                )}
              </>
            ) : (
              <p className="muted">
                Register a patient or click <strong>Start encounter</strong> on any patient in the directory below.
              </p>
            )}
            <Notice error={actionErr} success={actionMsg} />
          </div>
        </section>
      )}

      <section className="toolbar">
        <form onSubmit={onSearch} className="search-form">
          <input
            type="search"
            value={searchInput}
            onChange={(e) => setSearchInput(e.target.value)}
            placeholder="Search by external ID or patient name…"
            aria-label="Search patients"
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
        <Button type="button" tone="secondary" size="sm" onClick={load} disabled={loading}>
          Refresh
        </Button>
      </section>

      <Notice error={error} />

      {loading ? (
        <LoadingBlock label="Loading patient directory…" />
      ) : data && data.content.length === 0 ? (
        <EmptyState
          title="No patients found"
          body={search ? 'Try a different external ID or name.' : 'Register the first patient to begin recording encounters.'}
        />
      ) : (
        data && (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>External ID</th>
                    <th>Patient name</th>
                    <th>Age / Sex</th>
                    <th>Village</th>
                    <th>Registered</th>
                    <th></th>
                  </tr>
                </thead>
                <tbody>
                  {data.content.map((p) => (
                    <tr key={p.id}>
                      <td>
                        <strong className="mono">{p.externalId}</strong>
                      </td>
                      <td>
                        {p.fullName}
                        {p.phone && <small>{p.phone}</small>}
                      </td>
                      <td>
                        {p.age ?? '—'} yrs · {p.sex ?? '—'}
                      </td>
                      <td>{p.villageId || '—'}</td>
                      <td>{formatDateTime(p.createdAt)}</td>
                      <td className="td-actions">
                        {canCreate && (
                          <Button
                            size="sm"
                            tone="secondary"
                            onClick={() => {
                              setSelectedPatient(p);
                              setCreatedEncounter(null);
                              setActionErr('');
                              setActionMsg('');
                              window.scrollTo({ top: 0, behavior: 'smooth' });
                            }}
                          >
                            Start encounter
                          </Button>
                        )}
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
