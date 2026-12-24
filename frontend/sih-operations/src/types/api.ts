export type Role = 'ADMIN' | 'ASHA' | 'DOCTOR';
export type Flow = 'NORMAL' | 'SPECIAL';
export type Sex = 'FEMALE' | 'MALE' | 'OTHER';
export type Criticality = 'RED' | 'YELLOW' | 'GREEN';
export type ReferralStatus = 'RANKED' | 'CONFIRMED';
export type FollowUpStatus = 'OPEN' | 'COMPLETED' | 'CLOSED';
export type CaseStatus =
  | 'REGISTERED'
  | 'TRIAGED'
  | 'AWAITING_REVIEW'
  | 'DOCTOR_REVIEWED'
  | 'REFERRAL_RANKED'
  | 'REFERRAL_CONFIRMED'
  | 'SPECIAL_QUEUED'
  | 'IN_TREATMENT'
  | 'FOLLOWUP'
  | 'CLOSED';

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface User {
  id: string;
  name: string;
  email: string;
  role: Role;
  enabled: boolean;
  createdAt: string;
}

export interface UserAdmin extends User {
  updatedAt: string | null;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: User;
}

export interface Patient {
  id: string;
  externalId: string;
  fullName: string;
  age: number | null;
  sex: Sex | null;
  phone: string | null;
  villageId: string | null;
  createdAt: string;
  updatedAt?: string | null;
}

export interface CreatePatientPayload {
  externalId: string;
  fullName: string;
  age: number | null;
  sex: Sex | null;
  phone: string | null;
  villageId: string | null;
}

export interface Encounter {
  id: string;
  patientExternalId: string;
  patientFlow: Flow;
  villageId: string | null;
  arrivalAt: string;
  status: CaseStatus;
  createdByUserId: string;
  createdAt: string;
}

export interface TriageResult {
  id: string;
  encounterId: string;
  criticality: Criticality;
  input: Record<string, unknown>;
  result: Record<string, unknown>;
  createdAt: string;
}

export interface TriageSubmitResponse {
  encounterId: string;
  criticality: Criticality;
  result: Record<string, unknown>;
}

export interface ConditionResult {
  encounterId: string;
  symptoms: string;
  suspectedCondition: string;
  pipelineMode: string;
  note: string | null;
}

export interface DoctorReviewDetail {
  id: string;
  encounterId: string;
  reviewed: boolean;
  referralRequired: boolean;
  reviewerUserId: string | null;
  reviewerName: string | null;
  notes: string | null;
  reviewedAt: string;
}

export interface RankedFacility {
  facility_id: string;
  facility_name?: string;
  facility_type?: string;
  level?: string;
  distance_km?: number;
  estimated_load?: number;
  predicted_load_2h?: number;
  score?: number;
  final_score?: number;
  reason?: string;
  [key: string]: unknown;
}

export interface ReferralEngineResult {
  recommended_facility?: RankedFacility | null;
  alternatives?: RankedFacility[];
  required_capability?: string;
  [key: string]: unknown;
}

export interface ReferralDetail {
  id: string;
  encounterId: string;
  status: ReferralStatus;
  payload: Record<string, unknown>;
  result: ReferralEngineResult;
  selectedFacilityId: string | null;
  selectedFacilityName: string | null;
  createdAt: string;
}

export interface ReferralRankResponse {
  encounterId: string;
  mergedPayload: Record<string, unknown>;
  referralResult: ReferralEngineResult;
}

export interface SpecialCaseDetail {
  id: string;
  encounterId: string;
  pregnant: boolean;
  hasOtherDisease: boolean;
  privateDisease: boolean;
  diseaseDetails: string | null;
  privateDiseaseDetails: string | null;
  priority: number;
  priorityLabel: string;
  specialistRoute: string;
  queueStatus: string;
  createdAt: string;
}

export interface SpecialQueueItem {
  encounterId: string;
  patientExternalId: string;
  sex: string;
  arrivalAt: string;
  priority: number;
  priorityLabel: string;
  specialistRoute: string;
  queueStatus: string;
}

export interface TreatmentRecord {
  id: string;
  encounterId: string;
  clinicianUserId: string | null;
  clinicianName: string | null;
  notes: string;
  createdAt: string;
}

export interface FollowUpRecord {
  id: string;
  encounterId: string;
  scheduledFor: string | null;
  outcome: string | null;
  notes: string | null;
  status: FollowUpStatus;
  createdAt: string;
}

export interface EncounterDetail {
  encounter: Encounter;
  patient: Patient;
  triage: TriageResult | null;
  condition: ConditionResult | null;
  doctorReview: DoctorReviewDetail | null;
  referral: ReferralDetail | null;
  specialCase: SpecialCaseDetail | null;
  treatments: TreatmentRecord[];
  followUps: FollowUpRecord[];
}

export interface DashboardSummary {
  role: Role | string;
  patients: number;
  encounters: number;
  registered: number;
  awaitingTriage: number;
  awaitingCondition: number;
  awaitingDoctorReview: number;
  awaitingReferral: number;
  specialQueue: number;
  activeTreatment: number;
  closed: number;
}
