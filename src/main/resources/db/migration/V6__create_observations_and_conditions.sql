CREATE TABLE observations (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    encounter_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    code VARCHAR(80) NOT NULL,
    display VARCHAR(160) NOT NULL,
    value NUMERIC(12, 2) NOT NULL,
    unit VARCHAR(40) NOT NULL,
    effective_date_time TIMESTAMP NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_observations_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_observations_encounter FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_observations_practitioner FOREIGN KEY (practitioner_id) REFERENCES practitioners (id),
    CONSTRAINT chk_observations_status CHECK (status IN ('PRELIMINARY', 'FINAL', 'AMENDED'))
);

CREATE INDEX idx_observations_patient_id ON observations (patient_id);
CREATE INDEX idx_observations_encounter_id ON observations (encounter_id);

CREATE TABLE conditions (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    encounter_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    code VARCHAR(80) NOT NULL,
    display VARCHAR(160) NOT NULL,
    clinical_status VARCHAR(30) NOT NULL,
    verification_status VARCHAR(30) NOT NULL,
    recorded_date TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_conditions_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_conditions_encounter FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_conditions_practitioner FOREIGN KEY (practitioner_id) REFERENCES practitioners (id),
    CONSTRAINT chk_conditions_clinical_status CHECK (clinical_status IN ('ACTIVE', 'RESOLVED')),
    CONSTRAINT chk_conditions_verification_status CHECK (verification_status IN ('PROVISIONAL', 'CONFIRMED'))
);

CREATE INDEX idx_conditions_patient_id ON conditions (patient_id);
CREATE INDEX idx_conditions_encounter_id ON conditions (encounter_id);
