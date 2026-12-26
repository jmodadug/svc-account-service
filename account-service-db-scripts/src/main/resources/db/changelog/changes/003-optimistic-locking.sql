--liquibase formatted sql

-- Optimistic locking: every row that can change gets a version number. Saving a stale copy
-- (someone else changed the row since it was read) fails instead of silently overwriting.

--changeset rideapp:003-version-columns
ALTER TABLE users            ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE rider_profiles   ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE driver_profiles  ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE vehicles         ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE saved_places     ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE driver_documents ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
ALTER TABLE otp_codes        ADD COLUMN version BIGINT NOT NULL DEFAULT 0;
--rollback ALTER TABLE otp_codes        DROP COLUMN version;
--rollback ALTER TABLE driver_documents DROP COLUMN version;
--rollback ALTER TABLE saved_places     DROP COLUMN version;
--rollback ALTER TABLE vehicles         DROP COLUMN version;
--rollback ALTER TABLE driver_profiles  DROP COLUMN version;
--rollback ALTER TABLE rider_profiles   DROP COLUMN version;
--rollback ALTER TABLE users            DROP COLUMN version;
