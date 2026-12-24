import React, { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import {
  Badge,
  Button,
  EmptyState,
  Field,
  LoadingBlock,
  Notice,
  PatientSummary,
  WorkflowTimeline,
} from '../components/Ui';
import { CHRONIC_CONDITION_FLAGS, CONDITION_CHOICES, formatDateTime, formatStatus } from '../data/reference';
import { healthApi } from '../services/healthApi';
import type {
  ConditionResult,
  DoctorReviewDetail,
  EncounterDetail,
  FollowUpStatus,
  RankedFacility,
  ReferralDetail,
  ReferralEngineResult,
  Role,
  SpecialCaseDetail,
  TriageResult,
  User,
} from '../types/api';

const hasRole = (user: User, roles: Role[]) => roles.includes(user.role);

function useAction() {
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [busy, setBusy] = useState(false);

  const run = async (fn: () => Promise<string | void>) => {
    setError('');
    setSuccess('');
    setBusy(true);
    try {
      const msg = await fn();
      if (msg) setSuccess(msg);
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Request failed.');
    } finally {
      setBusy(false);
    }
  };

  return { error, success, busy, run, clear: () => { setError(''); setSuccess(''); } };
}

export function WorkspacePage({ user, initialId }: { user: User; initialId: string }) {
  const [idInput, setIdInput] = useState(initialId);
  const [activeId, setActiveId] = useState(initialId);
  const [detail, setDetail] = useState<EncounterDetail | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const loadDetail = useCallback(async (encounterId: string) => {
    const trimmed = encounterId.trim();
    if (!trimmed) return;
    setLoading(true);
    setError('');
    try {
      const res = await healthApi.encounterDetail(trimmed);
      setDetail(res);
      setActiveId(trimmed);
    } catch (err) {
      setDetail(null);
      setError(err instanceof Error ? err.message : 'Unable to load encounter detail.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    if (initialId) {
      setIdInput(initialId);
      void loadDetail(initialId);
    }
  }, [initialId, loadDetail]);

  const refresh = useCallback(async () => {
    if (activeId) await loadDetail(activeId);
  }, [activeId, loadDetail]);

  function onLookup(e: FormEvent) {
    e.preventDefault();
    void loadDetail(idInput);
  }

  return (
    <main className="page">
      <section className="workspace-search">
        <form onSubmit={onLookup}>
          <Field label="Encounter UUID">
            <input
              value={idInput}
              onChange={(e) => setIdInput(e.target.value)}
              placeholder="Paste an encounter UUID or open one from Patients, Encounters, or Worklists"
              required
            />
          </Field>
          <Button type="submit" disabled={loading}>
            {loading ? 'Loading…' : 'Open encounter'}
          </Button>
          {detail && (
            <Button type="button" tone="secondary" onClick={refresh} disabled={loading}>
              Refresh
            </Button>
          )}
        </form>
      </section>

      <Notice error={error} />

      {loading && !detail ? (
        <LoadingBlock label="Loading clinical record…" />
      ) : !detail ? (
        <EmptyState
          title="No encounter selected"
          body="Search by encounter UUID above, or open a case from Patients, Encounters, Operational Worklists, or the Special Queue."
        />
      ) : (
        <>
          <section className="clinical-header">
            <div>
              <p className="eyebrow">
                {detail.encounter.patientFlow} FLOW · VILLAGE {detail.encounter.villageId || 'UNRECORDED'}
              </p>
              <div className="inline-row">
                <h2>Encounter record</h2>
                <Badge value={detail.encounter.patientFlow} />
                <Badge value={detail.encounter.status} />
                {detail.triage && <Badge value={detail.triage.criticality} />}
                {detail.specialCase && (
                  <Badge value={detail.specialCase.priorityLabel.split(' ')[0] || `P${detail.specialCase.priority}`} />
                )}
              </div>
              <p className="muted mono">ID: {detail.encounter.id}</p>
              <p className="muted">Arrived {formatDateTime(detail.encounter.arrivalAt)}</p>
            </div>
            <PatientSummary patient={detail.patient} />
          </section>

          <WorkflowTimeline status={detail.encounter.status} flow={detail.encounter.patientFlow} />

          <section className="history-grid" aria-label="Recorded clinical history">
            {detail.encounter.patientFlow === 'SPECIAL' ? (
              <SpecialHistoryCard record={detail.specialCase} />
            ) : (
              <>
                <TriageHistoryCard record={detail.triage} />
                <ConditionHistoryCard record={detail.condition} />
                <ReviewHistoryCard record={detail.doctorReview} />
                <ReferralHistoryCard record={detail.referral} />
              </>
            )}
          </section>

          <section className="workflow-grid">
            {detail.encounter.patientFlow === 'SPECIAL' ? (
              <SpecialForm
                detail={detail}
                allowed={hasRole(user, ['ASHA', 'ADMIN'])}
                onDone={refresh}
              />
            ) : (
              <>
                <TriageForm
                  detail={detail}
                  allowed={hasRole(user, ['ASHA', 'ADMIN'])}
                  onDone={refresh}
                />
                <ConditionForm
                  detail={detail}
                  allowed={hasRole(user, ['ASHA', 'ADMIN'])}
                  onDone={refresh}
                />
                <DoctorReviewForm
                  detail={detail}
                  allowed={hasRole(user, ['DOCTOR', 'ADMIN'])}
                  onDone={refresh}
                />
                <ReferralForm
                  detail={detail}
                  allowed={hasRole(user, ['DOCTOR', 'ADMIN'])}
                  onDone={refresh}
                />
              </>
            )}
          </section>

          <section className="split mt-lg">
            <TreatmentPanel
              detail={detail}
              allowed={hasRole(user, ['DOCTOR', 'ADMIN'])}
              onDone={refresh}
            />
            <FollowUpPanel
              detail={detail}
              allowed={hasRole(user, ['DOCTOR', 'ADMIN'])}
              onDone={refresh}
            />
          </section>
        </>
      )}
    </main>
  );
}

/* ---------- History summary cards ---------- */

function TriageHistoryCard({ record }: { record: TriageResult | null }) {
  return (
    <article className="card history-card">
      <div className="card-head">
        <h3>Triage result</h3>
        {record ? <Badge value={record.criticality} /> : <span className="pill-muted">Pending</span>}
      </div>
      {record ? (
        <dl className="kv">
          <div>
            <dt>Criticality</dt>
            <dd>{record.criticality}</dd>
          </div>
          <div>
            <dt>Recorded</dt>
            <dd>{formatDateTime(record.createdAt)}</dd>
          </div>
          {record.result && typeof record.result.final_class === 'string' && (
            <div>
              <dt>Model output</dt>
              <dd>{record.result.final_class}</dd>
            </div>
          )}
          {record.result && typeof record.result.safety_flag === 'boolean' && (
            <div>
              <dt>Safety guard</dt>
              <dd>{record.result.safety_flag ? 'Triggered' : 'Clear'}</dd>
            </div>
          )}
        </dl>
      ) : (
        <p className="muted">Triage has not been run yet for this encounter.</p>
      )}
    </article>
  );
}

function ConditionHistoryCard({ record }: { record: ConditionResult | null }) {
  return (
    <article className="card history-card">
      <div className="card-head">
        <h3>Condition entry</h3>
        {record ? <Badge value="RECORDED" /> : <span className="pill-muted">Pending</span>}
      </div>
      {record ? (
        <dl className="kv">
          <div>
            <dt>Suspected condition</dt>
            <dd>{record.suspectedCondition}</dd>
          </div>
          <div>
            <dt>Symptoms</dt>
            <dd>{record.symptoms}</dd>
          </div>
          <div>
            <dt>Entry mode</dt>
            <dd className="mono">{record.pipelineMode}</dd>
          </div>
        </dl>
      ) : (
        <p className="muted">Symptoms and suspected condition have not been recorded yet.</p>
      )}
    </article>
  );
}

function ReviewHistoryCard({ record }: { record: DoctorReviewDetail | null }) {
  return (
    <article className="card history-card">
      <div className="card-head">
        <h3>Doctor review</h3>
        {record ? (
          <Badge value={record.reviewed ? 'DOCTOR_REVIEWED' : 'AWAITING_REVIEW'} />
        ) : (
          <span className="pill-muted">Pending</span>
        )}
      </div>
      {record ? (
        <dl className="kv">
          <div>
            <dt>Reviewer</dt>
            <dd>{record.reviewerName || '—'}</dd>
          </div>
          <div>
            <dt>Referral required</dt>
            <dd>{record.referralRequired ? 'Yes' : 'No'}</dd>
          </div>
          <div>
            <dt>Reviewed at</dt>
            <dd>{formatDateTime(record.reviewedAt)}</dd>
          </div>
          {record.notes && (
            <div>
              <dt>Notes</dt>
              <dd>{record.notes}</dd>
            </div>
          )}
        </dl>
      ) : (
        <p className="muted">No doctor review decision has been recorded yet.</p>
      )}
    </article>
  );
}

function ReferralHistoryCard({ record }: { record: ReferralDetail | null }) {
  return (
    <article className="card history-card">
      <div className="card-head">
        <h3>Referral</h3>
        {record ? <Badge value={record.status} /> : <span className="pill-muted">Not ranked</span>}
      </div>
      {record ? (
        <dl className="kv">
          <div>
            <dt>Status</dt>
            <dd>{formatStatus(record.status)}</dd>
          </div>
          <div>
            <dt>Selected facility</dt>
            <dd>{record.selectedFacilityName || record.selectedFacilityId || 'Awaiting confirmation'}</dd>
          </div>
          <div>
            <dt>Ranked at</dt>
            <dd>{formatDateTime(record.createdAt)}</dd>
          </div>
        </dl>
      ) : (
        <p className="muted">Normal referral ranking has not been generated yet.</p>
      )}
    </article>
  );
}

function SpecialHistoryCard({ record }: { record: SpecialCaseDetail | null }) {
  return (
    <article className="card history-card span-all">
      <div className="card-head">
        <h3>Special-case classification</h3>
        {record ? (
          <Badge value={record.priorityLabel.split(' ')[0] || `P${record.priority}`} />
        ) : (
          <span className="pill-muted">Not classified</span>
        )}
      </div>
      {record ? (
        <dl className="kv kv-wide">
          <div>
            <dt>Priority tier</dt>
            <dd>{record.priorityLabel}</dd>
          </div>
          <div>
            <dt>Specialist route</dt>
            <dd>{record.specialistRoute}</dd>
          </div>
          <div>
            <dt>Queue status</dt>
            <dd>{record.queueStatus}</dd>
          </div>
          <div>
            <dt>Flags</dt>
            <dd>
              {[
                record.pregnant ? 'Pregnant' : null,
                record.hasOtherDisease ? 'Other disease' : null,
                record.privateDisease ? 'Private/sensitive disease' : null,
              ]
                .filter(Boolean)
                .join(', ') || 'None'}
            </dd>
          </div>
          {record.diseaseDetails && (
            <div>
              <dt>Disease details</dt>
              <dd>{record.diseaseDetails}</dd>
            </div>
          )}
          {record.privateDiseaseDetails && (
            <div>
              <dt>Sensitive details</dt>
              <dd>{record.privateDiseaseDetails}</dd>
            </div>
          )}
        </dl>
      ) : (
        <p className="muted">This SPECIAL encounter has not been classified into P1/P2/P3 yet.</p>
      )}
    </article>
  );
}

/* ---------- Workflow action forms ---------- */

function RolePanel({
  title,
  subtitle,
  allowed,
  children,
}: {
  title: string;
  subtitle?: string;
  allowed: boolean;
  children: React.ReactNode;
}) {
  return (
    <article className="card form-panel">
      <h3>{title}</h3>
      {subtitle && <p className="muted small">{subtitle}</p>}
      {allowed ? children : <p className="muted">Your role does not have permission to submit this step.</p>}
    </article>
  );
}

function TriageForm({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();
  const [advanced, setAdvanced] = useState(false);
  const alreadyTriaged = Boolean(detail.triage) || detail.encounter.status !== 'REGISTERED';
  const defaultSex =
    detail.patient.sex === 'FEMALE' ? '1' : detail.patient.sex === 'MALE' ? '2' : '1';

  const defaultJson = useMemo(
    () =>
      JSON.stringify(
        {
          AGE: detail.patient.age ?? 35,
          SEX: Number(defaultSex),
          TEMPF: 98.6,
          PULSE: 84,
          RESPR: 16,
          BPSYS: 120,
          BPDIAS: 80,
          POPCT: 98,
          PAINSCALE: 2,
          TOTCHRON: 0,
        },
        null,
        2,
      ),
    [detail.patient.age, defaultSex],
  );

  function submitStructured(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const num = (k: string) => {
      const v = String(f.get(k) ?? '').trim();
      return v === '' ? undefined : Number(v);
    };
    const payload: Record<string, unknown> = {};
    const numericFields = ['AGE', 'SEX', 'TEMPF', 'PULSE', 'RESPR', 'BPSYS', 'BPDIAS', 'POPCT', 'PAINSCALE', 'ARREMS', 'SEEN72'];
    numericFields.forEach((k) => {
      const n = num(k);
      if (n !== undefined && !Number.isNaN(n)) payload[k] = n;
    });
    const rfv1 = String(f.get('RFV1') ?? '').trim();
    if (rfv1) payload.RFV1 = Number.isNaN(Number(rfv1)) ? rfv1 : Number(rfv1);

    let chronicCount = 0;
    CHRONIC_CONDITION_FLAGS.forEach(({ key }) => {
      if (f.get(key) === 'on') {
        payload[key] = 1;
        chronicCount += 1;
      } else {
        payload[key] = 0;
      }
    });
    payload.TOTCHRON = chronicCount;

    void act.run(async () => {
      const res = await healthApi.triage(detail.encounter.id, payload);
      await onDone();
      return `Triage completed: ${res.criticality}.`;
    });
  }

  function submitJson(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const raw = String(new FormData(e.currentTarget).get('payload') || '');
    void act.run(async () => {
      let parsed: unknown;
      try {
        parsed = JSON.parse(raw);
      } catch {
        throw new Error('Payload must be valid JSON.');
      }
      if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
        throw new Error('Payload must be a JSON object.');
      }
      const res = await healthApi.triage(detail.encounter.id, parsed as Record<string, unknown>);
      await onDone();
      return `Triage completed: ${res.criticality}.`;
    });
  }

  return (
    <RolePanel
      title="1. Triage assessment"
      subtitle="Vitals & history only — symptoms remain separate and are never sent to the triage model."
      allowed={allowed}
    >
      {alreadyTriaged ? (
        <p className="muted">
          Triage is already recorded ({detail.triage?.criticality ?? detail.encounter.status}). Re-running triage on a
          non-REGISTERED encounter is blocked by the backend.
        </p>
      ) : (
        <>
          <div className="toggle-row">
            <Button type="button" size="sm" tone={!advanced ? 'primary' : 'secondary'} onClick={() => setAdvanced(false)}>
              Vitals form
            </Button>
            <Button type="button" size="sm" tone={advanced ? 'primary' : 'secondary'} onClick={() => setAdvanced(true)}>
              Advanced JSON
            </Button>
          </div>
          {!advanced ? (
            <form onSubmit={submitStructured}>
              <div className="form-grid">
                <Field label="Age (yrs)">
                  <input name="AGE" type="number" min="0" max="130" defaultValue={detail.patient.age ?? 35} required />
                </Field>
                <Field label="Sex code" hint="1 = Female, 2 = Male">
                  <select name="SEX" defaultValue={defaultSex}>
                    <option value="1">Female (1)</option>
                    <option value="2">Male (2)</option>
                  </select>
                </Field>
                <Field label="Temp (°F)">
                  <input name="TEMPF" type="number" step="0.1" defaultValue="98.6" required />
                </Field>
                <Field label="Pulse (bpm)">
                  <input name="PULSE" type="number" defaultValue="84" required />
                </Field>
                <Field label="Resp. rate (/min)">
                  <input name="RESPR" type="number" defaultValue="16" required />
                </Field>
                <Field label="SpO2 (%)">
                  <input name="POPCT" type="number" min="0" max="100" defaultValue="98" required />
                </Field>
                <Field label="Systolic BP">
                  <input name="BPSYS" type="number" defaultValue="120" required />
                </Field>
                <Field label="Diastolic BP">
                  <input name="BPDIAS" type="number" defaultValue="80" required />
                </Field>
                <Field label="Pain scale (0–10)">
                  <input name="PAINSCALE" type="number" min="0" max="10" defaultValue="2" />
                </Field>
                <Field label="RFV1 code (optional)">
                  <input name="RFV1" type="text" placeholder="e.g. 10500" />
                </Field>
              </div>
              <fieldset className="checkbox-group">
                <legend>Known chronic conditions</legend>
                <div className="checkbox-grid">
                  {CHRONIC_CONDITION_FLAGS.map((c) => (
                    <label key={c.key} className="check">
                      <input type="checkbox" name={c.key} /> {c.label}
                    </label>
                  ))}
                </div>
              </fieldset>
              <Button disabled={act.busy}>{act.busy ? 'Running triage…' : 'Run triage model'}</Button>
            </form>
          ) : (
            <form onSubmit={submitJson}>
              <Field label="Triage JSON payload">
                <textarea name="payload" rows={9} defaultValue={defaultJson} className="mono" required />
              </Field>
              <Button disabled={act.busy}>{act.busy ? 'Running triage…' : 'Submit JSON payload'}</Button>
            </form>
          )}
        </>
      )}
      <Notice error={act.error} success={act.success} />
    </RolePanel>
  );
}

function ConditionForm({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();

  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const symptoms = String(f.get('symptoms') || '').trim();
    const condition = String(f.get('condition') || '').trim();
    void act.run(async () => {
      await healthApi.condition(detail.encounter.id, symptoms, condition);
      await onDone();
      return 'Condition information saved (validated manual entry).';
    });
  }

  return (
    <RolePanel
      title="2. Symptoms & condition"
      subtitle="Recorded separately as validated_manual_output; no ML condition score is fabricated."
      allowed={allowed}
    >
      <form onSubmit={submit}>
        <Field label="Symptoms / complaints">
          <textarea
            key={`${detail.encounter.id}-sym-${detail.condition?.symptoms ?? ''}`}
            name="symptoms"
            defaultValue={detail.condition?.symptoms ?? ''}
            placeholder="Describe patient-reported symptoms…"
            required
          />
        </Field>
        <Field label="Suspected condition" hint="Select from the referral capability mapping list.">
          <select
            key={`${detail.encounter.id}-cond-${detail.condition?.suspectedCondition ?? ''}`}
            name="condition"
            defaultValue={detail.condition?.suspectedCondition ?? ''}
            required
          >
            <option value="">Select condition…</option>
            {CONDITION_CHOICES.map((c) => (
              <option key={c.label} value={c.label}>
                {c.category} — {c.label}
              </option>
            ))}
          </select>
        </Field>
        <Button disabled={act.busy}>{act.busy ? 'Saving…' : detail.condition ? 'Update condition' : 'Save condition'}</Button>
      </form>
      <Notice error={act.error} success={act.success} />
    </RolePanel>
  );
}

function DoctorReviewForm({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();
  const ready = Boolean(detail.triage && detail.condition);

  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    const reviewed = f.get('reviewed') === 'true';
    const referralRequired = f.get('referral') === 'true';
    const notes = String(f.get('notes') || '').trim();
    void act.run(async () => {
      await healthApi.review(detail.encounter.id, reviewed, referralRequired, notes);
      await onDone();
      return 'Doctor review saved.';
    });
  }

  return (
    <RolePanel
      title="3. Doctor review"
      subtitle="Authenticated reviewer identity is captured automatically from the JWT session."
      allowed={allowed}
    >
      {!ready ? (
        <p className="muted">Complete both triage and condition entry before submitting a doctor review.</p>
      ) : (
        <form onSubmit={submit}>
          <Field label="Review decision">
            <select
              key={`${detail.encounter.id}-rev-${String(detail.doctorReview?.reviewed ?? true)}`}
              name="reviewed"
              defaultValue={detail.doctorReview ? String(detail.doctorReview.reviewed) : 'true'}
            >
              <option value="true">Reviewed</option>
              <option value="false">Awaiting further review</option>
            </select>
          </Field>
          <Field label="Referral decision">
            <select
              key={`${detail.encounter.id}-ref-${String(detail.doctorReview?.referralRequired ?? true)}`}
              name="referral"
              defaultValue={detail.doctorReview ? String(detail.doctorReview.referralRequired) : 'true'}
            >
              <option value="true">Referral required</option>
              <option value="false">Manage locally (no referral)</option>
            </select>
          </Field>
          <Field label="Clinical notes">
            <textarea
              key={`${detail.encounter.id}-notes-${detail.doctorReview?.notes ?? ''}`}
              name="notes"
              defaultValue={detail.doctorReview?.notes ?? ''}
              placeholder="Document review rationale and clinical guidance…"
            />
          </Field>
          <Button disabled={act.busy}>{act.busy ? 'Saving…' : 'Save doctor review'}</Button>
        </form>
      )}
      <Notice error={act.error} success={act.success} />
    </RolePanel>
  );
}

function ReferralForm({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();
  const [freshResult, setFreshResult] = useState<ReferralEngineResult | null>(null);

  useEffect(() => {
    setFreshResult(null);
  }, [detail.encounter.id]);

  const result = freshResult ?? detail.referral?.result ?? null;
  const choices = useMemo(() => {
    const arr: RankedFacility[] = [];
    if (result?.recommended_facility) arr.push(result.recommended_facility);
    if (Array.isArray(result?.alternatives)) arr.push(...result.alternatives);
    return arr;
  }, [result]);

  const canRank = Boolean(detail.doctorReview?.reviewed && detail.doctorReview?.referralRequired);
  const confirmedId = detail.referral?.status === 'CONFIRMED' ? detail.referral.selectedFacilityId : null;

  return (
    <RolePanel
      title="4. Referral ranking & confirmation"
      subtitle="Merger payload is constructed server-side from persisted records only."
      allowed={allowed}
    >
      {!canRank ? (
        <p className="muted">
          Requires a completed doctor review with <strong>Referral required</strong> enabled.
        </p>
      ) : (
        <>
          <div className="button-row">
            <Button
              type="button"
              disabled={act.busy}
              onClick={() =>
                void act.run(async () => {
                  const res = await healthApi.rankReferral(detail.encounter.id);
                  setFreshResult(res.referralResult);
                  await onDone();
                  return 'Referral ranking generated from the frozen engine.';
                })
              }
            >
              {act.busy ? 'Ranking…' : choices.length ? 'Re-run referral ranking' : 'Generate facility ranking'}
            </Button>
          </div>

          {choices.length > 0 && (
            <div className="facility-list">
              {choices.map((f, i) => {
                const isConfirmed = confirmedId === f.facility_id;
                const distance = typeof f.distance_km === 'number' ? `${f.distance_km.toFixed(1)} km` : null;
                const load =
                  typeof f.predicted_load_2h === 'number'
                    ? `${Math.round(f.predicted_load_2h * 100)}%`
                    : typeof f.estimated_load === 'number'
                      ? String(f.estimated_load)
                      : null;
                const score =
                  typeof f.final_score === 'number'
                    ? f.final_score.toFixed(2)
                    : typeof f.score === 'number'
                      ? f.score.toFixed(2)
                      : null;

                return (
                  <div className={`facility ${isConfirmed ? 'confirmed' : ''}`} key={f.facility_id}>
                    <div className="facility-info">
                      <div className="inline-row">
                        <Badge value={isConfirmed ? 'CONFIRMED' : i === 0 ? 'RECOMMENDED' : `ALT_${i}`} />
                        <strong>{f.facility_name || f.facility_id}</strong>
                      </div>
                      <span className="muted mono">{f.facility_id}</span>
                      <div className="facility-metrics">
                        {f.facility_type && <span>Type: {f.facility_type}</span>}
                        {distance && <span>Distance: {distance}</span>}
                        {load && <span>Predicted load: {load}</span>}
                        {score && <span>Score: {score}</span>}
                      </div>
                    </div>
                    {!confirmedId && (
                      <Button
                        type="button"
                        tone={i === 0 ? 'primary' : 'secondary'}
                        size="sm"
                        disabled={act.busy}
                        onClick={() =>
                          void act.run(async () => {
                            await healthApi.confirmReferral(detail.encounter.id, f.facility_id);
                            await onDone();
                            return `Referral confirmed for ${f.facility_name || f.facility_id}.`;
                          })
                        }
                      >
                        Confirm
                      </Button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </>
      )}
      <Notice error={act.error} success={act.success} />
    </RolePanel>
  );
}

function SpecialForm({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();

  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const f = new FormData(e.currentTarget);
    void act.run(async () => {
      await healthApi.classifySpecial(detail.encounter.id, {
        pregnant: f.get('pregnant') === 'on',
        hasOtherDisease: f.get('other') === 'on',
        privateDisease: f.get('private') === 'on',
        diseaseDetails: String(f.get('details') || '').trim(),
        privateDiseaseDetails: String(f.get('privateDetails') || '').trim(),
      });
      await onDone();
      return 'Special case classified and added to the priority queue.';
    });
  }

  return (
    <RolePanel
      title="Special-case classification"
      subtitle="P1 = Pregnant + other/private disease, P2 = Pregnant only, P3 = Private/sensitive disease. Bypasses normal referral ranking."
      allowed={allowed}
    >
      <form onSubmit={submit}>
        <label className="check">
          <input
            key={`p-${detail.specialCase?.pregnant}`}
            name="pregnant"
            type="checkbox"
            defaultChecked={detail.specialCase?.pregnant ?? false}
          />{' '}
          Pregnant (female patients only)
        </label>
        <label className="check">
          <input
            key={`o-${detail.specialCase?.hasOtherDisease}`}
            name="other"
            type="checkbox"
            defaultChecked={detail.specialCase?.hasOtherDisease ?? false}
          />{' '}
          Has other disease
        </label>
        <label className="check">
          <input
            key={`pr-${detail.specialCase?.privateDisease}`}
            name="private"
            type="checkbox"
            defaultChecked={detail.specialCase?.privateDisease ?? false}
          />{' '}
          Private / sensitive disease
        </label>
        <Field label="Other disease details">
          <textarea name="details" defaultValue={detail.specialCase?.diseaseDetails ?? ''} />
        </Field>
        <Field label="Private disease details">
          <textarea name="privateDetails" defaultValue={detail.specialCase?.privateDiseaseDetails ?? ''} />
        </Field>
        <Button disabled={act.busy}>
          {act.busy ? 'Classifying…' : detail.specialCase ? 'Update classification' : 'Classify and queue'}
        </Button>
      </form>
      <Notice error={act.error} success={act.success} />
    </RolePanel>
  );
}

function TreatmentPanel({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();

  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const formEl = e.currentTarget;
    const notes = String(new FormData(formEl).get('notes') || '').trim();
    void act.run(async () => {
      await healthApi.treatment(detail.encounter.id, notes);
      formEl.reset();
      await onDone();
      return 'Treatment note saved.';
    });
  }

  return (
    <article className="card">
      <div className="card-head">
        <h3>Treatment notes ({detail.treatments.length})</h3>
      </div>

      {detail.treatments.length === 0 ? (
        <p className="muted">No treatment records logged yet.</p>
      ) : (
        <ul className="timeline-list">
          {detail.treatments.map((t) => (
            <li key={t.id}>
              <div className="inline-row between">
                <strong>{t.clinicianName || 'Clinician'}</strong>
                <span className="muted small">{formatDateTime(t.createdAt)}</span>
              </div>
              <p>{t.notes}</p>
            </li>
          ))}
        </ul>
      )}

      {allowed && (
        <form onSubmit={submit} className="mt-md border-top pt-md">
          <Field label="Add treatment / consultation note">
            <textarea name="notes" placeholder="Document medication, stabilization, or consultation…" required />
          </Field>
          <Button disabled={act.busy} size="sm">
            {act.busy ? 'Saving…' : 'Record treatment'}
          </Button>
          <Notice error={act.error} success={act.success} />
        </form>
      )}
    </article>
  );
}

function FollowUpPanel({
  detail,
  allowed,
  onDone,
}: {
  detail: EncounterDetail;
  allowed: boolean;
  onDone: () => Promise<void>;
}) {
  const act = useAction();

  function submit(e: FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const formEl = e.currentTarget;
    const f = new FormData(formEl);
    const outcome = String(f.get('outcome') || '').trim();
    const notes = String(f.get('notes') || '').trim();
    const status = String(f.get('status') || 'OPEN') as FollowUpStatus;
    void act.run(async () => {
      await healthApi.followUp(detail.encounter.id, outcome, notes, status);
      formEl.reset();
      await onDone();
      return status === 'CLOSED' ? 'Follow-up recorded and encounter closed.' : 'Follow-up recorded.';
    });
  }

  return (
    <article className="card">
      <div className="card-head">
        <h3>Follow-ups &amp; closure ({detail.followUps.length})</h3>
      </div>

      {detail.followUps.length === 0 ? (
        <p className="muted">No follow-up entries recorded yet.</p>
      ) : (
        <ul className="timeline-list">
          {detail.followUps.map((f) => (
            <li key={f.id}>
              <div className="inline-row between">
                <Badge value={f.status} />
                <span className="muted small">{formatDateTime(f.createdAt)}</span>
              </div>
              {f.outcome && (
                <p>
                  <strong>Outcome:</strong> {f.outcome}
                </p>
              )}
              {f.notes && <p>{f.notes}</p>}
            </li>
          ))}
        </ul>
      )}

      {allowed && (
        <form onSubmit={submit} className="mt-md border-top pt-md">
          <Field label="Follow-up outcome">
            <input name="outcome" placeholder="e.g. Stable, discharged, continuing care" />
          </Field>
          <Field label="Follow-up notes">
            <textarea name="notes" placeholder="Optional follow-up observations or next steps…" />
          </Field>
          <Field label="Follow-up status" hint="Selecting CLOSED marks the encounter as CLOSED.">
            <select name="status" defaultValue="OPEN">
              <option value="OPEN">OPEN</option>
              <option value="COMPLETED">COMPLETED</option>
              <option value="CLOSED">CLOSED (close case)</option>
            </select>
          </Field>
          <Button disabled={act.busy} size="sm">
            {act.busy ? 'Saving…' : 'Save follow-up'}
          </Button>
          <Notice error={act.error} success={act.success} />
        </form>
      )}
    </article>
  );
}
