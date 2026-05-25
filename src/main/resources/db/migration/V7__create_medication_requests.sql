CREATE TABLE medication_requests (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    encounter_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    medication VARCHAR(160) NOT NULL,
    dosage VARCHAR(80) NOT NULL,
    frequency VARCHAR(80) NOT NULL,
    duration VARCHAR(80) NOT NULL,
    instructions VARCHAR(255),
    status VARCHAR(30) NOT NULL,
    authored_on TIMESTAMP NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_medication_requests_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_medication_requests_encounter FOREIGN KEY (encounter_id) REFERENCES encounters (id),
    CONSTRAINT fk_medication_requests_practitioner FOREIGN KEY (practitioner_id) REFERENCES practitioners (id),
    CONSTRAINT chk_medication_requests_status CHECK (status IN ('ACTIVE', 'COMPLETED', 'CANCELLED'))
);

CREATE INDEX idx_medication_requests_patient_id ON medication_requests (patient_id);
CREATE INDEX idx_medication_requests_encounter_id ON medication_requests (encounter_id);
