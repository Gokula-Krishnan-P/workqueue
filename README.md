# WorkQueue – Background Job Processing System

WorkQueue is a Java Spring Boot application that accepts background job requests through REST APIs, stores them in PostgreSQL, and processes them asynchronously.

It provides job status tracking, automatic retries, failure handling, and recovery of jobs that get stuck during processing.

## Features

- Submit background jobs through REST APIs
- Store job details and execution status in PostgreSQL
- Process jobs asynchronously using Spring's `@Async`
- Automatically identify and claim pending jobs
- Prevent duplicate job dispatch through atomic job claiming
- Track job execution status
- Retry failed jobs up to a maximum of 3 attempts
- Implement exponential backoff between retries
- Store failure reasons for unsuccessful jobs
- Recover jobs stuck in the `PROCESSING` state
- Validate incoming API requests
- Handle application errors with centralized exception handling
- Unit tests using JUnit and Mockito

## Technology Stack

| Technology | Purpose |
|---|---|
| Java 25 | Programming language |
| Spring Boot 4.2.0 | Application framework |
| Spring MVC | REST API development |
| Spring Data JPA | Database operations |
| Hibernate | ORM |
| PostgreSQL | Database |
| Maven | Build and dependency management |
| JUnit 5 | Unit testing |
| Mockito | Mocking dependencies |
| Postman | API testing |

## Architecture

The application follows a layered architecture.

```text
                Client
                  |
                  v
             JobController
                  |
                  v
              JobService
                  |
                  v
             JobRepository
                  |
                  v
              PostgreSQL


             JobRecoveryScheduler
                     |
                     v
              Find Pending Jobs
                     |
                     v
              Claim Job Atomically
                     |
                     v
                 JobWorker
                     |
                     v
              Execute Background Job
                     |
           +---------+---------+
           |                   |
           v                   v
       COMPLETED             FAILED
                               |
                               v
                         Retry Handling
```

## Job Processing Flow

1. A client submits a job using the REST API.
2. The controller validates the incoming request.
3. The service creates and saves the job with `PENDING` status.
4. The scheduler periodically searches for eligible pending jobs.
5. The repository atomically changes a job from `PENDING` to `PROCESSING` when it successfully claims it.
6. The background worker executes the job asynchronously.
7. The job is marked `COMPLETED` if execution succeeds.
8. If execution fails, the system records the failure reason and schedules a retry.
9. After the maximum number of attempts, the job is marked `FAILED`.
10. The scheduler also checks for jobs that have remained stuck in `PROCESSING` and attempts recovery.

## Job Statuses

| Status | Description |
|---|---|
| PENDING | Job is waiting to be processed |
| PROCESSING | Job is currently being executed |
| COMPLETED | Job execution succeeded |
| FAILED | Job exhausted its retry attempts |

## Retry Mechanism

WorkQueue supports a maximum of 3 execution attempts.

It uses exponential backoff for retries:

| Failed attempt | Retry delay |
|---|---|
| First | 5 seconds |
| Second | 10 seconds |
| Third | Marked as FAILED |

The system also records the failure reason so that unsuccessful jobs can be inspected.

## REST API Endpoints

Base URL: `http://localhost:8080`

### 1. Submit a Job

**Endpoint:** `POST /api/jobs`

**Request Body:**

```json
{
  "taskName": "SEND_EMAIL",
  "payload": "Send welcome email to user@example.com"
}
```

**Success Response:** `201 Created`

The response contains the created job and its initial status.

### 2. Get All Jobs

**Endpoint:** `GET /api/jobs`

Returns the list of jobs stored in the database.

### 3. Get Job by ID

**Endpoint:** `GET /api/jobs/{id}`

Example:

```text
GET http://localhost:8080/api/jobs/1
```

Returns the details and current status of the requested job.

### Error Handling

The application provides structured error responses.

- `400 Bad Request` – Invalid request data
- `404 Not Found` – Requested job does not exist
- `500 Internal Server Error` – Unexpected server error

## Validation

Job requests are validated before being saved.

- Task name is required.
- Task name cannot exceed 100 characters.
- Payload cannot exceed 5000 characters.

## Getting Started

### Prerequisites

Install the following:

- Java JDK 25
- PostgreSQL
- Git

### 1. Clone the Repository

```bash
git clone https://github.com/Gokula-Krishnan-P/workqueue.git
```

### 2. Navigate to the Project

```bash
cd workqueue
```

### 3. Create the PostgreSQL Database

Create a database named:

```sql
CREATE DATABASE workqueue_db;
```

### 4. Configure Database Connection

Open `src/main/resources/application.properties`.

Configure the PostgreSQL URL, username, and password to match your local PostgreSQL installation.

Do not commit actual database passwords or other secrets to GitHub.

### 5. Run the Application

On Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

The application starts at:

```text
http://localhost:8080
```

## Running Tests

Run the test suite using:

```powershell
.\mvnw.cmd clean test
```

The project includes unit tests for:

- JobService
- JobWorker
- JobRecoveryScheduler

## Project Structure

```text
src
├── main
│   ├── java
│   │   └── com.workquene.workquene
│   │       ├── controller
│   │       ├── dto
│   │       ├── entity
│   │       ├── exception
│   │       ├── repository
│   │       └── service
│   │
│   └── resources
│       └── application.properties
│
└── test
    └── java
        └── com.workquene.workquene
            └── service
```

## Future Improvements

- Distributed job processing across multiple application instances
- Message broker integration
- Persistent worker coordination
- Job prioritization
- Authentication and authorization
- Docker-based deployment
- Advanced monitoring and metrics

## Author

**Gokula Krishnan P**

Java | Spring Boot | REST APIs | PostgreSQL
