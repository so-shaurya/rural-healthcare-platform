import type { CaseStatus } from '../types/api';

// Canonical condition choices mirrored verbatim from ml/referral engine/condition_capability_map.csv.
export const CONDITION_CHOICES: { label: string; category: string }[] = [
  { label: 'Acute coronary syndrome', category: 'Cardiac' },
  { label: 'Suspected heart attack', category: 'Cardiac' },
  { label: 'Severe chest pain with cardiac suspicion', category: 'Cardiac' },
  { label: 'Heart rhythm problem', category: 'Cardiac' },
  { label: 'Suspected stroke', category: 'Neurological' },
  { label: 'Recurrent seizure', category: 'Neurological' },
  { label: 'Acute neurological deficit', category: 'Neurological' },
  { label: 'Kidney failure', category: 'Renal' },
  { label: 'Severe renal disease', category: 'Renal' },
  { label: 'Renal complication', category: 'Renal' },
  { label: 'Fracture', category: 'Orthopedic' },
  { label: 'Major bone injury', category: 'Orthopedic' },
  { label: 'Joint injury requiring specialist care', category: 'Orthopedic' },
  { label: 'Severe breathing difficulty', category: 'Respiratory' },
  { label: 'Asthma exacerbation', category: 'Respiratory' },
  { label: 'Respiratory distress', category: 'Respiratory' },
  { label: 'Pregnancy complication', category: 'Maternal' },
  { label: 'Obstetric concern', category: 'Maternal' },
  { label: 'Child illness requiring referral', category: 'Paediatric' },
  { label: 'Paediatric emergency concern', category: 'Paediatric' },
  { label: 'Major trauma', category: 'Trauma' },
  { label: 'Road traffic injury', category: 'Trauma' },
  { label: 'Acute abdomen requiring surgical review', category: 'Surgical' },
  { label: 'Suspected appendicitis', category: 'Surgical' },
  { label: 'Severe skin condition', category: 'Dermatology' },
  { label: 'Persistent fever / general medical problem', category: 'General' },
  { label: 'General medical referral', category: 'General' },
  { label: 'Routine primary-care referral', category: 'Primary' },
];

export const NORMAL_WORKFLOW_STEPS: CaseStatus[] = [
  'REGISTERED',
  'TRIAGED',
  'DOCTOR_REVIEWED',
  'REFERRAL_RANKED',
  'REFERRAL_CONFIRMED',
  'IN_TREATMENT',
  'FOLLOWUP',
  'CLOSED',
];

export const SPECIAL_WORKFLOW_STEPS: CaseStatus[] = [
  'REGISTERED',
  'SPECIAL_QUEUED',
  'IN_TREATMENT',
  'FOLLOWUP',
  'CLOSED',
];

export const ALL_CASE_STATUSES: CaseStatus[] = [
  'REGISTERED',
  'TRIAGED',
  'AWAITING_REVIEW',
  'DOCTOR_REVIEWED',
  'REFERRAL_RANKED',
  'REFERRAL_CONFIRMED',
  'SPECIAL_QUEUED',
  'IN_TREATMENT',
  'FOLLOWUP',
  'CLOSED',
];

export const CHRONIC_CONDITION_FLAGS: { key: string; label: string }[] = [
  { key: 'ASTHMA', label: 'Asthma' },
  { key: 'HTN', label: 'Hypertension' },
  { key: 'DIABETES', label: 'Diabetes' },
  { key: 'CAD', label: 'Coronary artery disease' },
  { key: 'CHF', label: 'Heart failure (CHF)' },
  { key: 'COPD', label: 'COPD' },
  { key: 'CKD', label: 'Chronic kidney disease' },
  { key: 'CANCER', label: 'Cancer' },
  { key: 'CEBVD', label: 'Cerebrovascular disease' },
  { key: 'OBESITY', label: 'Obesity' },
];

export function formatDateTime(value?: string | null): string {
  if (!value) return '—';
  const d = new Date(value);
  return Number.isNaN(d.getTime()) ? value : d.toLocaleString();
}

export function formatStatus(value: string): string {
  return value.replaceAll('_', ' ');
}
