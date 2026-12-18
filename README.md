# Small Library Management System

A backend web application for managing a small library (school, department, club, or community library) built with **Java 25 LTS** and **Spring Boot 4.2.1**.

This project is designed with a dual purpose:
1. **Master Object-Oriented Programming (OOP), SOLID Principles, and Design Patterns** on a practical business domain rather than abstract toy examples.
2. **Build modern Java backend skills** using Spring Boot Web, Spring Data JPA, Bean Validation, RFC 7807 error handling, OpenAPI/Swagger, and automated testing.

For the full domain analysis, Class Diagram, ERD, API blueprint, and OOP study notes, see [docs/library-management-research.md](docs/library-management-research.md).

---

## Learning Goals & OOP Design Principles

Rather than modeling entities as passive data bags (*Anemic Domain Model*) with raw setters manipulated by services, this project emphasizes a **Rich Domain Model**:

- **Encapsulation & Invariant Protection:** State transitions and business rules belong inside domain entities (e.g., `BookCopy.markAsBorrowed()`, `Loan.completeReturn(...)`, `Member.validateCanBorrow(...)`), preventing invalid states across the application.
- **Abstraction & Polymorphism (Strategy Pattern):** Core policies such as overdue fine calculation are modeled behind interfaces (e.g., `FineCalculationStrategy`), making the circulation logic open for extension and closed for modification (**OCP**).
- **Composition over Inheritance:** Membership tiers (`STANDARD`, `STUDENT`, `VIP`) and fine strategies are composed rather than hard-coded into rigid JPA entity subclasses, allowing member tiers to change cleanly over time.
- **Judicious Inheritance:** Shared persistence metadata lives in `@MappedSuperclass` `BaseAuditableEntity`, and domain errors inherit from a clean `LibraryException` hierarchy.
- **Dependency Inversion:** Services depend on abstractions (repositories, strategy interfaces) wired via **constructor injection**.

---

## Tech Stack

| Layer / Tool | Technology | Notes |
|---|---|---|
| **Language** | **Java 25 LTS** | Uses Java `record` DTOs, `java.time` API, and modern language features |
| **Framework** | **Spring Boot 4.2.1** | Built on Spring Framework 7 / Jakarta EE 11 |
| **Web Layer** | **Spring Web MVC** (`spring-boot-starter-webmvc`) | RESTful JSON API + RFC 7807 `ProblemDetail` error responses |
| **Persistence** | **Spring Data JPA** (Hibernate) | Entity lifecycle, repository abstraction, optimistic locking (`@Version`) |
| **Databases** | **H2** (in-memory) & **PostgreSQL** driver | H2 + `spring-boot-h2console` for fast local dev/tests; PostgreSQL ready for Phase 2+ |
| **Validation** | **Jakarta Bean Validation** | Request payload validation via `@Valid` |
| **API Docs** | **SpringDoc OpenAPI 3.3.0** | Interactive Swagger UI at `/swagger-ui.html` |
| **Build Tool** | **Maven Wrapper** (`mvnw` / `mvnw.cmd`) | Consistent builds without requiring a global Maven installation |
| **Testing** | **JUnit**, **Mockito**, **Spring Boot Test** | Unit tests, `@WebMvcTest` slice tests, and `@SpringBootTest` integration tests |

---

## Architecture & Project Structure

The codebase follows a **Layered Architecture** organized with a **Package-by-Feature** layout under `com.library`:

```text
small-library-management-system/
├── .mvn/wrapper/
├── docs/
│   ├── library-management-research.md              # Architecture, ERD, Class Diagram & OOP guide
│   └── conventional-commit-with-gitmoji-ai-prompt.md
├── src/
│   ├── main/
│   │   ├── java/com/library/
│   │   │   ├── LibraryManagementApplication.java   # Spring Boot entry point
│   │   │   ├── common/
│   │   │   │   ├── config/                         # JpaAuditingConfig, OpenApiConfig
│   │   │   │   ├── entity/                         # BaseAuditableEntity (@MappedSuperclass)
│   │   │   │   ├── exception/                      # LibraryException hierarchy & GlobalExceptionHandler
│   │   │   │   ├── util/                           # DomainPreconditions validation helpers
│   │   │   │   └── web/                            # HealthController (/api/v1/health)
│   │   │   ├── book/                               # Category, Book, BookCopy, CopyStatus
│   │   │   ├── member/                             # Member, MemberType, MemberStatus
│   │   │   ├── loan/                               # Loan, LoanStatus, ReturnCondition, FineCalculationStrategy impls
│   │   │   ├── auth/                               # Authentication & RBAC security module (placeholder)
│   │   │   └── report/                             # Overdue & inventory reporting module (placeholder)
│   │   └── resources/
│   │       └── application.yml                     # H2, H2 console, JPA & Swagger UI configuration
│   └── test/
│       └── java/com/library/
│           ├── LibraryManagementApplicationTests.java
│           ├── book/BookCopyTest.java
│           ├── common/web/HealthControllerTest.java
│           ├── loan/FineCalculationStrategyTest.java
│           ├── loan/LoanTest.java
│           └── member/MemberTest.java
├── mvnw / mvnw.cmd
├── pom.xml
└── README.md
```

---

## Current Status & Implementation Roadmap

- [x] **Phase 0 — Project Bootstrap & Core Infrastructure (Completed)**
  - Spring Boot `4.2.1` + Java `25` Maven skeleton (`pom.xml`, `application.yml`).
  - `BaseAuditableEntity` with isolated `JpaAuditingConfig` (keeps `@WebMvcTest` slices clean).
  - Domain exception hierarchy (`LibraryException`, `ResourceNotFoundException`, `BusinessRuleException`, `DuplicateResourceException`) mapped to RFC 7807 `ProblemDetail` via `GlobalExceptionHandler`.
  - Health endpoint (`GET /api/v1/health`), SpringDoc OpenAPI (`OpenApiConfig`), H2 Console, and module `package-info.java` placeholders.
  - Smoke-tested with `LibraryManagementApplicationTests` and `HealthControllerTest`.
- [x] **Phase 1 — Core OOP Domain Model & Unit Tests (Completed)**
  - Rich domain entities (`Category`, `Book`, `BookCopy`, `Member`, `Loan`) with invariant enforcement and optimistic locking `@Version` fields.
  - Domain enums (`CopyStatus`, `ReturnCondition`, `MemberType`, `MemberStatus`, `LoanStatus`) and `FineCalculationStrategy` implementations (`StandardFineStrategy`, `StudentFineStrategy`, `VipFineStrategy`, `ProgressiveFineStrategy`).
  - Verified with pure JUnit 5 + AssertJ unit tests (`BookCopyTest`, `MemberTest`, `FineCalculationStrategyTest`, `LoanTest`).
- [ ] **Phase 2 — RESTful API, Persistence & Flyway**
  - Implement repositories, DTOs (`record`), service layer, Flyway schema migrations, and PostgreSQL integration.
- [ ] **Phase 3 — Security, Search & Concurrency Control**
  - Add Spring Security (BCrypt, RBAC for `ADMIN` / `LIBRARIAN` / `MEMBER`, JWT), JPA `Specification` search with pagination, and `@Version` optimistic locking tests.
- [ ] **Phase 4 — Extensions**
  - Book reservations, overdue/inventory reports, CSV export, and Docker Compose setup.

---

## Getting Started

### Prerequisites

- **JDK 25 LTS** (e.g., Eclipse Temurin 25)
- **Maven** is *not* required globally — use the included Maven Wrapper (`mvnw.cmd` on Windows, `./mvnw` on macOS/Linux).

> **Windows Note:** If you just installed JDK 25 and an existing terminal does not recognize `java`, restart your terminal/IDE or temporarily set `JAVA_HOME` in your PowerShell session:
> ```powershell
> $env:JAVA_HOME = 'C:\Program Files\Eclipse Adoptium\jdk-25.0.5.10002-hotspot'
> $env:Path = "$env:JAVA_HOME\bin;$env:Path"
> ```

### Build & Run

**Windows (PowerShell):**

```powershell
# Run all tests
.\mvnw.cmd test

# Start the Spring Boot application
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**

```bash
# Run all tests
./mvnw test

# Start the Spring Boot application
./mvnw spring-boot:run
```

### Local Verification Endpoints

| Endpoint | URL | Details |
|---|---|---|
| **Health Check API** | `http://localhost:8080/api/v1/health` | Returns app status, name, Java version, and timestamp |
| **Swagger UI (OpenAPI)** | `http://localhost:8080/swagger-ui.html` | Interactive API documentation and testing |
| **OpenAPI JSON Spec** | `http://localhost:8080/v3/api-docs` | Raw OpenAPI 3 specification |
| **H2 Database Console** | `http://localhost:8080/h2-console` | JDBC URL: `jdbc:h2:mem:librarydb` \| User: `sa` \| Password: *(empty)* |

---

## Documentation & Conventions

- **Architecture & Study Guide (Vietnamese):** [docs/library-management-research.md](docs/library-management-research.md)
- **Git Commit Convention:** [docs/conventional-commit-with-gitmoji-ai-prompt.md](docs/conventional-commit-with-gitmoji-ai-prompt.md) (Conventional Commits 1.0.0 + Gitmoji)
