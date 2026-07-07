-- Initial schema migration for pivot-{module}-core
-- Replace {module} with your module name (e.g. collaboratif, pilotage, agilite)
--
-- This schema is created and managed by ModuleFlywayConfigurer (pivot-core-starter).
-- pivot-core manages the 'public' schema; this module manages the '{module}' schema.
-- Cross-schema FK: only to public.tenants(id) and public.teams(id).

CREATE SCHEMA IF NOT EXISTS {module};
