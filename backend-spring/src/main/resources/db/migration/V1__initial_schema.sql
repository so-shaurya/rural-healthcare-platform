CREATE TABLE users (
    id UUID PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(160) NOT NULL,
    password_hash VARCHAR(255),
    role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'ASHA', 'DOCTOR')),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE patients (
    id UUID PRIMARY KEY,
    external_id VARCHAR(80) NOT NULL UNIQUE,
    full_name VARCHAR(160),
    age INTEGER CHECK (age IS NULL OR age BETWEEN 0 AND 130),
    sex VARCHAR(20),
    phone VARCHAR(40),
    village_id VARCHAR(80),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE encounters (
    id UUID PRIMARY KEY,
    patient_id UUID NOT NULL REFERENCES patients(id),
    patient_flow VARCHAR(20) NOT NULL CHECK (patient_flow IN ('NORMAL', 'SPECIAL')),
    village_id VARCHAR(80),
    arrival_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(40) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE triage_results (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL UNIQUE REFERENCES encounters(id) ON DELETE CASCADE,
    criticality VARCHAR(20) NOT NULL CHECK (criticality IN ('RED', 'YELLOW', 'GREEN')),
    input_json TEXT NOT NULL,
    result_json TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE condition_results (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL UNIQUE REFERENCES encounters(id) ON DELETE CASCADE,
    symptoms TEXT NOT NULL,
    suspected_condition VARCHAR(160) NOT NULL,
    pipeline_mode VARCHAR(80) NOT NULL,
    result_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE doctor_reviews (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL UNIQUE REFERENCES encounters(id) ON DELETE CASCADE,
    reviewer_user_id UUID REFERENCES users(id),
    reviewed BOOLEAN NOT NULL,
    referral_required BOOLEAN NOT NULL,
    notes TEXT,
    reviewed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE referrals (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL UNIQUE REFERENCES encounters(id) ON DELETE CASCADE,
    payload_json TEXT NOT NULL,
    result_json TEXT NOT NULL,
    selected_facility_id VARCHAR(80),
    selected_facility_name VARCHAR(200),
    status VARCHAR(20) NOT NULL CHECK (status IN ('RANKED', 'CONFIRMED', 'COMPLETED', 'CANCELLED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE special_cases (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL UNIQUE REFERENCES encounters(id) ON DELETE CASCADE,
    is_pregnant BOOLEAN NOT NULL DEFAULT FALSE,
    has_other_disease BOOLEAN NOT NULL DEFAULT FALSE,
    private_disease BOOLEAN NOT NULL DEFAULT FALSE,
    disease_details TEXT,
    private_disease_details TEXT,
    priority INTEGER NOT NULL CHECK (priority IN (1, 2, 3)),
    priority_label VARCHAR(80) NOT NULL,
    specialist_route VARCHAR(240) NOT NULL,
    queue_status VARCHAR(40) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE treatments (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL REFERENCES encounters(id) ON DELETE CASCADE,
    clinician_user_id UUID REFERENCES users(id),
    notes TEXT NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE followups (
    id UUID PRIMARY KEY,
    encounter_id UUID NOT NULL REFERENCES encounters(id) ON DELETE CASCADE,
    scheduled_for TIMESTAMP WITH TIME ZONE,
    outcome TEXT,
    notes TEXT,
    status VARCHAR(20) NOT NULL CHECK (status IN ('OPEN', 'COMPLETED', 'CLOSED')),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY,
    actor_user_id UUID REFERENCES users(id),
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id VARCHAR(80),
    details_json TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_encounters_patient_id ON encounters(patient_id);
CREATE INDEX idx_encounters_status ON encounters(status);
CREATE INDEX idx_special_cases_priority ON special_cases(priority, created_at);
CREATE INDEX idx_followups_encounter_id ON followups(encounter_id);
CREATE INDEX idx_treatments_encounter_id ON treatments(encounter_id);
