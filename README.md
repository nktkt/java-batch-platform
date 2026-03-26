# Java Batch Processing Platform

## Overview

This repository provides a production-oriented Java batch processing platform built with `Spring Boot 3`, `Spring Batch 5`, and `PostgreSQL`.

It is designed for strict operational environments such as financial institutions and government systems, where the following qualities matter:

- accuracy
- reproducibility
- idempotency
- auditability
- safe restart and rerun behavior
- duplicate execution prevention
- file integrity verification
- sensitive data protection
- long-term maintainability

The platform implements three core batch functions:

- CSV import
- database update
- daily report generation

It also includes cross-cutting operational controls such as audit logging, execution locking, restart control, file history, record error history, and report history.

## Architecture

The platform is split into three main jobs:

- `csvImportJob`
  - pre-checks input directories and file naming rules
  - validates file integrity and CSV headers
  - streams CSV records one by one
  - validates each record
  - stores valid rows into a staging table
  - stores invalid rows into `record_error_history`
  - writes an error CSV for skipped records
  - moves processed files to `archive` or `error`

- `customerUpsertJob`
  - validates the target file history
  - acquires an execution lock
  - reads validated staging records
  - performs idempotent upsert into the business table
  - records insert, update, and no-change counts

- `dailyReportJob`
  - acquires a business-date lock
  - aggregates daily metrics from the database
  - outputs both CSV and Excel reports
  - stores metadata in `report_history`

Operational and audit tables:

- `batch_job_history`
- `batch_step_history`
- `batch_file_history`
- `record_error_history`
- `job_execution_lock`
- `report_history`

Spring Batch metadata tables are initialized from the official PostgreSQL schema.

## Technology Stack

- Java 21
- Maven
- Spring Boot 3.3.x
- Spring Batch 5.x
- Spring Data JPA
- JDBC Template
- PostgreSQL
- OpenCSV
- Apache POI
- Jakarta Validation
- Spring Scheduling
- Jakarta Mail extension point
- JUnit 5
- Mockito
- Testcontainers
- Logback

## Directory Structure

```text
.
├── docs
│   ├── architecture.md
│   └── operations-note.md
├── src
│   ├── main
│   │   ├── java/com/example/batch
│   │   │   ├── api/admin
│   │   │   ├── app
│   │   │   ├── batch/config
│   │   │   ├── batch/job
│   │   │   ├── batch/listener
│   │   │   ├── batch/processor
│   │   │   ├── batch/writer
│   │   │   ├── common
│   │   │   ├── domain
│   │   │   ├── infra
│   │   │   ├── repository
│   │   │   ├── scheduler
│   │   │   └── service
│   │   └── resources
│   │       ├── application*.yml
│   │       ├── logback-spring.xml
│   │       ├── samples
│   │       └── schema.sql
│   └── test
│       ├── java/com/example/batch
│       └── resources
├── pom.xml
└── README.md
```

## Database Schema

Main business and audit tables:

- `customer_data`
- `customer_data_staging`
- `batch_job_history`
- `batch_step_history`
- `batch_file_history`
- `record_error_history`
- `job_execution_lock`
- `report_history`

Schema file:

- [`src/main/resources/schema.sql`](src/main/resources/schema.sql)

## Configuration

The application uses `application.yml` and profile-specific files:

- `local`
- `dev`
- `stg`
- `prod`

Key configurable properties include:

- database connection
- scheduler cron
- batch enable/disable
- input, work, archive, error, and report directories
- chunk size
- skip limit
- retry limit
- file max count
- business date
- lock timeout
- masking flag
- mail settings template

Configuration files:

- [`src/main/resources/application.yml`](src/main/resources/application.yml)
- [`src/main/resources/application-local.yml`](src/main/resources/application-local.yml)
- [`src/main/resources/application-dev.yml`](src/main/resources/application-dev.yml)
- [`src/main/resources/application-stg.yml`](src/main/resources/application-stg.yml)
- [`src/main/resources/application-prod.yml`](src/main/resources/application-prod.yml)

## Prerequisites

Before running the application, prepare PostgreSQL and set:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/batch_platform_local
export DB_USERNAME=batch_user
export DB_PASSWORD=batch_password
```

## Local Run

Run with the local profile:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Default runtime directories:

- `./runtime/input`
- `./runtime/work`
- `./runtime/archive`
- `./runtime/error`
- `./runtime/report`

Sample CSV:

- [`src/main/resources/samples/CUST_UPDATE_20260326010101.csv`](src/main/resources/samples/CUST_UPDATE_20260326010101.csv)

## Manual Job Execution

### Run CSV Import

```bash
export BATCH_COMMAND=RUN
export BATCH_JOB_NAME=csvImportJob
export BATCH_BUSINESS_DATE=2026-03-26
export BATCH_TARGET_FILE=CUST_UPDATE_20260326010101.csv
export BATCH_ACTOR_ID=operator01
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Run Customer Upsert

```bash
export BATCH_COMMAND=RUN
export BATCH_JOB_NAME=customerUpsertJob
export BATCH_BUSINESS_DATE=2026-03-26
export BATCH_TARGET_FILE=CUST_UPDATE_20260326010101.csv
export BATCH_ACTOR_ID=operator01
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Run the Full Daily Pipeline

```bash
export BATCH_COMMAND=PIPELINE
export BATCH_BUSINESS_DATE=2026-03-26
export BATCH_ACTOR_ID=operator01
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

### Restart a Failed Job

```bash
export BATCH_COMMAND=RESTART
export BATCH_EXECUTION_ID=123
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

## Scheduled Execution

- The scheduler uses `application.batch.scheduler.cron`
- `local` defaults to `enabled=false`
- `dev`, `stg`, and `prod` default to `enabled=true`
- The scheduler entry point is `DailyBatchScheduler`

## Input and Output File Handling

- input files arrive in `input`
- temporary error CSV files are written to `work`
- successfully processed source files move to `archive`
- failed source files move to `error`
- generated reports are written to `report`
- SHA-256 hash, record count, and receive timestamp are stored in `batch_file_history`

## Restart and Rerun Procedure

1. Check `batch_job_history` and identify the failed `spring_job_execution_id`
2. Review `record_error_history` and application logs
3. Confirm file state, database state, and remaining locks
4. Run restart with `BATCH_COMMAND=RESTART`
5. If restart is not appropriate, fix the root cause and re-submit a new file

## Failure Investigation Checklist

- Is there any remaining lock in `job_execution_lock`?
- Is `batch_file_history.status` still `PROCESSING`?
- Are records stuck in `customer_data_staging.processing_status = 'PENDING'`?
- Did skipped records exceed the configured skip limit?
- Was the source file moved to `archive` or `error`?

## How to Read Audit Tables

- `batch_job_history`
  - who ran what, with which parameters, when it started, when it ended, and what the result was

- `batch_step_history`
  - step-level read, write, skip, commit, rollback, and exit information

- `batch_file_history`
  - file receive time, hash, counts, movement path, and processing status

- `record_error_history`
  - line number, field name, error type, message, and raw source record

- `report_history`
  - generated report file names, paths, output timestamp, and summary payload

- `job_execution_lock`
  - duplicate execution prevention and lock lifecycle state

## Logging Notes

- logs are structured to include `executionId`, `jobName`, and `businessDate`
- sensitive values should not be logged in plain text
- job start, job end, counts, retry events, and failure causes are logged clearly
- the design is ready for future JSON logging extension

## Security Notes

- database and mail credentials are externalized via environment variables
- file name rules, extension checks, and path traversal protection are enforced
- sensitive customer data must not be logged in full
- audit tables are designed as append-oriented operational evidence
- the infrastructure is structured for future SFTP and PGP integration

## Testing

Implemented test coverage includes:

- CSV parsing test
- validation test
- file naming rule test
- hash calculation test
- duplicate file detection test
- service unit test
- repository integration test
- Spring Batch job test
- normal flow
- skip flow
- fatal failure flow
- restart-related coverage
- duplicate execution prevention coverage
- report output test
- PostgreSQL integration testing with Testcontainers

Run tests:

```bash
mvn test
```

Note:

- Testcontainers-based tests are skipped automatically when Docker is not available

## Push to a New GitHub Repository

If you want to publish this project to a new GitHub repository:

```bash
git init
git add .
git commit -m "Initial commit"
git branch -M main
git remote add origin https://github.com/<your-account>/<your-repo>.git
git push -u origin main
```

If the repository already exists locally and only the remote is missing:

```bash
git remote add origin https://github.com/<your-account>/<your-repo>.git
git push -u origin main
```

## Future Enhancements

- SFTP inbound and outbound adapters
- PGP encryption and decryption
- PDF report generation
- Jakarta Mail implementation
- more explicit logical delete policy handling
- partitioned processing for larger datasets
- structured JSON audit logs

## Additional Documentation

- [`docs/architecture.md`](docs/architecture.md)
- [`docs/operations-note.md`](docs/operations-note.md)
- [`src/main/resources/schema.sql`](src/main/resources/schema.sql)
- [`src/main/resources/application.yml`](src/main/resources/application.yml)
