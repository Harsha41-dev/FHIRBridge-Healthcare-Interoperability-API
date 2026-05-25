CREATE TABLE encounters (
    id BIGSERIAL PRIMARY KEY,
    identifier VARCHAR(80) NOT NULL,
    patient_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    appointment_id BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP,
    encounter_type VARCHAR(80) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_encounters_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_encounters_practitioner FOREIGN KEY (practitioner_id) REFERENCES practitioners (id),
    CONSTRAINT fk_encounters_appointment FOREIGN KEY (appointment_id) REFERENCES appointments (id),
    CONSTRAINT uk_encounters_identifier UNIQUE (identifier),
    CONSTRAINT uk_encounters_appointment_id UNIQUE (appointment_id),
    CONSTRAINT chk_encounters_status CHECK (status IN ('IN_PROGRESS', 'FINISHED', 'CANCELLED'))
);

CREATE INDEX idx_encounters_patient_id ON encounters (patient_id);
CREATE INDEX idx_encounters_practitioner_id ON encounters (practitioner_id);
