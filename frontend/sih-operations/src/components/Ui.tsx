import React from 'react';
import { NORMAL_WORKFLOW_STEPS, SPECIAL_WORKFLOW_STEPS, formatStatus } from '../data/reference';
import type { CaseStatus, Flow, Patient } from '../types/api';

export function Button({
  tone = 'primary',
  size = 'md',
  className = '',
  ...rest
}: React.ButtonHTMLAttributes<HTMLButtonElement> & {
  tone?: 'primary' | 'secondary' | 'danger' | 'ghost';
  size?: 'sm' | 'md';
}) {
  return <button className={`button ${tone} ${size} ${className}`.trim()} {...rest} />;
}

export function Badge({ value }: { value: string }) {
  const key = value.toLowerCase().replace(/\s+/g, '_');
  return <span className={`badge ${key}`}>{formatStatus(value)}</span>;
}

export function Notice({
  error,
  success,
  info,
}: {
  error?: string;
  success?: string;
  info?: string;
}) {
  if (error) return <div className="notice error" role="alert">{error}</div>;
  if (success) return <div className="notice success" role="status">{success}</div>;
  if (info) return <div className="notice info">{info}</div>;
  return null;
}

export function Field({
  label,
  hint,
  children,
}: {
  label: string;
  hint?: string;
  children: React.ReactNode;
}) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
      {hint && <small className="field-hint">{hint}</small>}
    </label>
  );
}

export function EmptyState({ title, body, action }: { title: string; body?: string; action?: React.ReactNode }) {
  return (
    <div className="empty-state">
      <strong>{title}</strong>
      {body && <p>{body}</p>}
      {action}
    </div>
  );
}

export function LoadingBlock({ label = 'Loading records…' }: { label?: string }) {
  return <div className="loading">{label}</div>;
}

export function Pagination({
  page,
  totalPages,
  totalElements,
  onChange,
}: {
  page: number;
  totalPages: number;
  totalElements: number;
  onChange: (nextPage: number) => void;
}) {
  if (totalPages <= 1 && totalElements === 0) return null;
  return (
    <div className="pagination">
      <span className="muted">
        {totalElements} record{totalElements === 1 ? '' : 's'} · Page {totalPages === 0 ? 0 : page + 1} of{' '}
        {totalPages || 1}
      </span>
      <div className="pagination-controls">
        <Button tone="secondary" size="sm" type="button" disabled={page <= 0} onClick={() => onChange(page - 1)}>
          Previous
        </Button>
        <Button
          tone="secondary"
          size="sm"
          type="button"
          disabled={page + 1 >= totalPages}
          onClick={() => onChange(page + 1)}
        >
          Next
        </Button>
      </div>
    </div>
  );
}

export function PatientSummary({ patient }: { patient: Patient }) {
  return (
    <div className="patient-card">
      <strong>{patient.fullName}</strong>
      <span className="mono">{patient.externalId}</span>
      <span>
        {patient.age ?? '—'} yrs · {patient.sex ? formatStatus(patient.sex) : 'Sex not recorded'}
      </span>
      <span>
        {patient.villageId ? `Village ${patient.villageId}` : 'Village not recorded'}
        {patient.phone ? ` · ${patient.phone}` : ''}
      </span>
    </div>
  );
}

export function WorkflowTimeline({ status, flow }: { status: CaseStatus; flow: Flow }) {
  const steps = flow === 'SPECIAL' ? SPECIAL_WORKFLOW_STEPS : NORMAL_WORKFLOW_STEPS;
  const active =
    status === 'AWAITING_REVIEW' ? steps.indexOf('TRIAGED') : steps.indexOf(status);

  return (
    <div className="timeline" aria-label="Encounter workflow progress">
      {steps.map((step, i) => {
        const cls = i < active ? 'complete' : i === active ? 'current' : '';
        return (
          <div key={step} className={cls}>
            <span />
            <small>{formatStatus(step)}</small>
          </div>
        );
      })}
    </div>
  );
}
