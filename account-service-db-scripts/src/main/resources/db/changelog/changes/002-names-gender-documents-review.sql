--liquibase formatted sql

-- Registration v2: first/last name + optional gender, driver document uploads, admin review.
-- Never edit these changesets after they have run anywhere: add 003-... instead.

--changeset rideapp:002-users-first-last-name-gender
ALTER TABLE users ADD COLUMN first_name VARCHAR(40);
ALTER TABLE users ADD COLUMN last_name  VARCHAR(40);
ALTER TABLE users ADD COLUMN gender     VARCHAR(20);   -- optional: FEMALE, MALE, NON_BINARY, PREFER_NOT_TO_SAY
UPDATE users
   SET first_name = LEFT(split_part(name, ' ', 1), 40),
       last_name  = CASE WHEN position(' ' IN name) > 0 THEN LEFT(substring(name FROM position(' ' IN name) + 1), 40) END
 WHERE name IS NOT NULL;
ALTER TABLE users DROP COLUMN name;
ALTER TABLE users ADD CONSTRAINT users_gender_chk CHECK (gender IN ('FEMALE', 'MALE', 'NON_BINARY', 'PREFER_NOT_TO_SAY'));
--rollback ALTER TABLE users DROP CONSTRAINT users_gender_chk;
--rollback ALTER TABLE users ADD COLUMN name VARCHAR(80);
--rollback UPDATE users SET name = NULLIF(TRIM(CONCAT_WS(' ', first_name, last_name)), '');
--rollback ALTER TABLE users DROP COLUMN gender;
--rollback ALTER TABLE users DROP COLUMN last_name;
--rollback ALTER TABLE users DROP COLUMN first_name;

--changeset rideapp:002-driver-documents-upload-details
ALTER TABLE driver_documents RENAME COLUMN file_url TO storage_key;   -- where the file is kept (local folder now, S3 later)
ALTER TABLE driver_documents ADD COLUMN file_name        VARCHAR(255) NOT NULL DEFAULT '';
ALTER TABLE driver_documents ADD COLUMN content_type     VARCHAR(100) NOT NULL DEFAULT 'application/octet-stream';
ALTER TABLE driver_documents ADD COLUMN size_bytes       BIGINT       NOT NULL DEFAULT 0;
ALTER TABLE driver_documents ADD COLUMN rejection_reason VARCHAR(300);
ALTER TABLE driver_documents DROP CONSTRAINT doc_type_chk;
ALTER TABLE driver_documents ADD CONSTRAINT doc_type_chk
    CHECK (doc_type IN ('LICENSE', 'INSURANCE', 'REGISTRATION', 'VEHICLE_PHOTO', 'PROFILE_PHOTO'));
-- REPLACED: an older upload of the same type that a newer one replaced
ALTER TABLE driver_documents DROP CONSTRAINT doc_status_chk;
ALTER TABLE driver_documents ADD CONSTRAINT doc_status_chk
    CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'REPLACED'));
--rollback ALTER TABLE driver_documents DROP CONSTRAINT doc_status_chk;
--rollback ALTER TABLE driver_documents ADD CONSTRAINT doc_status_chk CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'));
--rollback ALTER TABLE driver_documents DROP CONSTRAINT doc_type_chk;
--rollback ALTER TABLE driver_documents ADD CONSTRAINT doc_type_chk CHECK (doc_type IN ('LICENSE', 'INSURANCE', 'REGISTRATION'));
--rollback ALTER TABLE driver_documents DROP COLUMN rejection_reason;
--rollback ALTER TABLE driver_documents DROP COLUMN size_bytes;
--rollback ALTER TABLE driver_documents DROP COLUMN content_type;
--rollback ALTER TABLE driver_documents DROP COLUMN file_name;
--rollback ALTER TABLE driver_documents RENAME COLUMN storage_key TO file_url;

--changeset rideapp:002-driver-profiles-review
ALTER TABLE driver_profiles ADD COLUMN applied_at       TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE driver_profiles ADD COLUMN reviewed_by      UUID;           -- admin user id
ALTER TABLE driver_profiles ADD COLUMN rejection_reason VARCHAR(300);
CREATE INDEX driver_profiles_status_idx ON driver_profiles (approval_status, applied_at);
--rollback DROP INDEX driver_profiles_status_idx;
--rollback ALTER TABLE driver_profiles DROP COLUMN rejection_reason;
--rollback ALTER TABLE driver_profiles DROP COLUMN reviewed_by;
--rollback ALTER TABLE driver_profiles DROP COLUMN applied_at;
