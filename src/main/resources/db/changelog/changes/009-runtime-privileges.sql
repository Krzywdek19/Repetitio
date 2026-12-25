--liquibase formatted sql
--changeset repetitio:009-runtime-privileges splitStatements:false
-- Fresh Compose installations configure the migrator's session at role creation.
-- A combined owner/runtime account cannot be isolated with table grants.
DO $$
DECLARE
    runtime_role text := nullif(current_setting('repetitio.runtime_role', true), '');
BEGIN
    IF runtime_role IS NOT NULL AND runtime_role <> current_user THEN
        EXECUTE format('REVOKE ALL ON TABLE databasechangelog, databasechangeloglock FROM %I', runtime_role);
        EXECUTE format('REVOKE UPDATE, DELETE ON TABLE accepted_reviews FROM %I', runtime_role);
    END IF;
END $$;
