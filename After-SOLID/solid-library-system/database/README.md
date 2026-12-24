# Database Directory

PostgreSQL 16 normalized database scripts for the **SOLID Principles Library Management System** (`ICT 431-2`).

## Structure

- `schema/01_schema.sql` — Normalized tables, constraints, partial unique indexes, and query indexes.
- `schema/02_initial_config.sql` — Reference roles (`ADMIN`, `LIBRARIAN`) and default `library_settings`.
- `seeds/01_dev_seed.sql` — Sample development data (staff demo accounts, categories, authors, books, physical copies, members, loans, returns, and fines). **Development use only.**

## Applying Scripts to Docker PostgreSQL

Ensure the `solid-library-postgres` container is running (`docker compose -f docker/docker-compose.yml --env-file docker/.env up -d`), then apply in order from the project root:

```powershell
Get-Content database/schema/01_schema.sql | docker exec -i solid-library-postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
Get-Content database/schema/02_initial_config.sql | docker exec -i solid-library-postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
Get-Content database/seeds/01_dev_seed.sql | docker exec -i solid-library-postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```
