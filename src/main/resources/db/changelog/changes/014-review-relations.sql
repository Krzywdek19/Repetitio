--liquibase formatted sql
--changeset repetitio:014-review-relations splitStatements:false
-- Keep table identities, history, grants, indexes, triggers and foreign keys intact.
SET LOCAL lock_timeout = '5s';
ALTER TABLE learning_progress RENAME TO review_schedules;
ALTER TABLE accepted_reviews RENAME TO review_logs;
