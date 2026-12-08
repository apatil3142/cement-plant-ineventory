# Cement Products Inventory & Production Management System

End-to-end Manufacturing ERP & Inventory Management System for a cement block production plant.

## Monorepo Layout

```text
.
├── backend/     # Java 21 + Spring Boot 3 modular monolith (REST /api/v1, Flyway, PostgreSQL, JWT/RBAC)
├── frontend/    # React + TypeScript + Vite + Tailwind CSS + TanStack Query + React Hook Form/Zod
├── infra/       # Nginx reverse proxy configuration
└── docker-compose.yml
```

## Quick Start (Local Development)

### 1. Start PostgreSQL via Docker Compose
```bash
docker compose up -d postgres
```

### 2. Run Spring Boot Backend (Java 21)
```bash
export JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```
- API Base URL: `http://localhost:8080/api/v1`
- Swagger / OpenAPI UI: `http://localhost:8080/swagger-ui.html`
- Default Dev Admin: `admin` / `Admin@123` (auto-seeded on first startup in `dev` profile)

### 3. Run React Frontend (Node 22)
```bash
cd frontend
npm install
npm run dev
```
- Frontend URL: `http://localhost:5173` (proxies `/api` to `http://localhost:8080`)

### 4. Full Stack via Docker Compose
```bash
docker compose --profile full up --build
```
- Unified App via Nginx: `http://localhost:8088`
