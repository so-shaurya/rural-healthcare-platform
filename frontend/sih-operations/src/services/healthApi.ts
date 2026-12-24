import { api, buildQuery } from './apiClient';
import type {
  AuthResponse,
  CaseStatus,
  ConditionResult,
  CreatePatientPayload,
  DashboardSummary,
  DoctorReviewDetail,
  Encounter,
  EncounterDetail,
  Flow,
  FollowUpRecord,
  FollowUpStatus,
  PageResponse,
  Patient,
  ReferralDetail,
  ReferralRankResponse,
  Role,
  SpecialQueueItem,
  TreatmentRecord,
  TriageResult,
  TriageSubmitResponse,
  User,
  UserAdmin,
} from '../types/api';

export const healthApi = {
  // Authentication
  login: (email: string, password: string) =>
    api<AuthResponse>('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    }),
  register: (name: string, email: string, password: string, role: Exclude<Role, 'ADMIN'>) =>
    api<AuthResponse>('/api/auth/register', {
      method: 'POST',
      body: JSON.stringify({ name, email, password, role }),
    }),
  me: () => api<User>('/api/auth/me'),

  // Dashboard
  dashboard: () => api<DashboardSummary>('/api/v1/dashboard'),

  // Patients
  listPatients: (search = '', page = 0, size = 15) =>
    api<PageResponse<Patient>>(`/api/v1/patients${buildQuery({ search, page, size, sort: 'createdAt,desc' })}`),
  patient: (externalId: string) =>
    api<Patient>(`/api/v1/patients/${encodeURIComponent(externalId)}`),
  createPatient: (body: CreatePatientPayload) =>
    api<Patient>('/api/v1/patients', { method: 'POST', body: JSON.stringify(body) }),

  // Encounters
  listEncounters: (opts: { flow?: Flow | ''; status?: CaseStatus | ''; page?: number; size?: number } = {}) =>
    api<PageResponse<Encounter>>(
      `/api/v1/encounters${buildQuery({
        flow: opts.flow || undefined,
        status: opts.status || undefined,
        page: opts.page ?? 0,
        size: opts.size ?? 15,
        sort: 'arrivalAt,desc',
      })}`,
    ),
  createEncounter: (externalId: string, patientFlow: Flow, villageId?: string) =>
    api<Encounter>(`/api/v1/patients/${encodeURIComponent(externalId)}/encounters`, {
      method: 'POST',
      body: JSON.stringify({ patientFlow, villageId: villageId?.trim() || null }),
    }),
  encounter: (id: string) => api<Encounter>(`/api/v1/encounters/${encodeURIComponent(id)}`),
  encounterDetail: (id: string) =>
    api<EncounterDetail>(`/api/v1/encounters/${encodeURIComponent(id)}/detail`),

  // Worklists
  worklistTriage: (page = 0, size = 15) =>
    api<PageResponse<Encounter>>(`/api/v1/worklists/triage${buildQuery({ page, size, sort: 'arrivalAt,asc' })}`),
  worklistCondition: (page = 0, size = 15) =>
    api<PageResponse<Encounter>>(`/api/v1/worklists/condition${buildQuery({ page, size, sort: 'arrivalAt,asc' })}`),
  worklistDoctorReview: (page = 0, size = 15) =>
    api<PageResponse<Encounter>>(
      `/api/v1/worklists/doctor-review${buildQuery({ page, size, sort: 'arrivalAt,asc' })}`,
    ),
  worklistReferral: (page = 0, size = 15) =>
    api<PageResponse<Encounter>>(`/api/v1/worklists/referral${buildQuery({ page, size, sort: 'arrivalAt,asc' })}`),

  // Clinical History Read APIs
  getTriageResult: (id: string) =>
    api<TriageResult>(`/api/v1/encounters/${encodeURIComponent(id)}/triage-result`),
  getCondition: (id: string) =>
    api<ConditionResult>(`/api/condition/${encodeURIComponent(id)}`),
  getDoctorReview: (id: string) =>
    api<DoctorReviewDetail>(`/api/v1/encounters/${encodeURIComponent(id)}/doctor-review`),
  getReferral: (id: string) =>
    api<ReferralDetail>(`/api/v1/encounters/${encodeURIComponent(id)}/referral`),
  getTreatments: (id: string) =>
    api<TreatmentRecord[]>(`/api/v1/encounters/${encodeURIComponent(id)}/treatments`),
  getFollowUps: (id: string) =>
    api<FollowUpRecord[]>(`/api/v1/encounters/${encodeURIComponent(id)}/followups`),

  // Clinical Workflow Write APIs
  triage: (id: string, payload: Record<string, unknown>) =>
    api<TriageSubmitResponse>(`/api/triage/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify({ payload }),
    }),
  condition: (id: string, symptoms: string, suspectedCondition: string) =>
    api<ConditionResult>(`/api/condition/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify({ symptoms, suspectedCondition }),
    }),
  review: (id: string, reviewed: boolean, referralRequired: boolean, notes: string) =>
    api(`/api/doctor-review/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify({ reviewed, referralRequired, notes }),
    }),
  rankReferral: (id: string) =>
    api<ReferralRankResponse>(`/api/referral/${encodeURIComponent(id)}`, { method: 'POST' }),
  confirmReferral: (id: string, facilityId: string) =>
    api(`/api/referral/${encodeURIComponent(id)}/confirm`, {
      method: 'POST',
      body: JSON.stringify({ facilityId }),
    }),
  classifySpecial: (
    id: string,
    body: {
      pregnant: boolean;
      hasOtherDisease: boolean;
      privateDisease: boolean;
      diseaseDetails?: string;
      privateDiseaseDetails?: string;
    },
  ) =>
    api(`/api/special/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify(body),
    }),
  specialQueue: () => api<{ queue: SpecialQueueItem[] }>('/api/special-queue'),
  treatment: (id: string, notes: string) =>
    api(`/api/treatment/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify({ notes }),
    }),
  followUp: (id: string, outcome: string, notes: string, status: FollowUpStatus) =>
    api(`/api/followup/${encodeURIComponent(id)}`, {
      method: 'POST',
      body: JSON.stringify({ outcome, notes, status }),
    }),

  // Admin
  listUsers: (search = '', page = 0, size = 15) =>
    api<PageResponse<UserAdmin>>(`/api/admin/users${buildQuery({ search, page, size, sort: 'createdAt,desc' })}`),
  getUser: (id: string) => api<UserAdmin>(`/api/admin/users/${encodeURIComponent(id)}`),
  updateUser: (id: string, role: Role, enabled: boolean) =>
    api<UserAdmin>(`/api/admin/users/${encodeURIComponent(id)}`, {
      method: 'PATCH',
      body: JSON.stringify({ role, enabled }),
    }),
};
