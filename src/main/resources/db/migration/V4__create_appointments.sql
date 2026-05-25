CREATE TABLE appointments (
    id BIGSERIAL PRIMARY KEY,
    patient_id BIGINT NOT NULL,
    practitioner_id BIGINT NOT NULL,
    start_time TIMESTAMP NOT NULL,
    end_time TIMESTAMP NOT NULL,
    status VARCHAR(30) NOT NULL,
    reason VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_appointments_patient FOREIGN KEY (patient_id) REFERENCES patients (id),
    CONSTRAINT fk_appointments_practitioner FOREIGN KEY (practitioner_id) REFERENCES practitioners (id),
    CONSTRAINT chk_appointments_status CHECK (status IN ('PROPOSED', 'BOOKED', 'FULFILLED', 'CANCELLED', 'NO_SHOW')),
    CONSTRAINT chk_appointments_time_range CHECK (start_time < end_time)
);

CREATE INDEX idx_appointments_patient_id ON appointments (patient_id);
CREATE INDEX idx_appointments_practitioner_id ON appointments (practitioner_id);
CREATE INDEX idx_appointments_start_time ON appointments (start_time);

CREATE UNIQUE INDEX uk_appointments_booked_practitioner_start
ON appointments (practitioner_id, start_time)
WHERE status = 'BOOKED';
