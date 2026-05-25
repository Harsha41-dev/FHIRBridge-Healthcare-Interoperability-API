CREATE TABLE practitioners (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    identifier VARCHAR(80) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    specialization VARCHAR(120) NOT NULL,
    license_number VARCHAR(120) NOT NULL,
    phone VARCHAR(30),
    email VARCHAR(255),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_practitioners_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uk_practitioners_user_id UNIQUE (user_id),
    CONSTRAINT uk_practitioners_identifier UNIQUE (identifier),
    CONSTRAINT uk_practitioners_license_number UNIQUE (license_number)
);
