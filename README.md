# Campus Carbon Point System

Campus low-carbon point management system built with Spring Boot and Uni-app. It supports user registration and login, task submission with proof uploads, administrator review, point awards, dashboards, and total, weekly, and monthly leaderboards.

## Technology

- Backend: Java 21, Spring Boot, Spring Security, JWT, Spring Data JPA, MySQL
- Frontend: Uni-app, Vue

## Repository Layout

```text
backend/   Spring Boot API service
frontend/  Uni-app client
```

## Prerequisites

- JDK 21 (Spring Boot 3.x requires JDK 17 or later)
- MySQL 8.x
- IntelliJ IDEA for the backend
- HBuilderX for the Uni-app frontend

## Run Locally

1. Create a MySQL database named `carbon_db`.
2. Configure the following backend environment variables in IntelliJ IDEA or your terminal:

```text
DB_URL=jdbc:mysql://localhost:3306/carbon_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=your_mysql_password
JWT_SECRET=use_a_random_secret_with_at_least_32_characters
```

3. Open `backend` in IntelliJ IDEA, select JDK 21 as the Project SDK, and run `CarbonBackendApplication`.
4. Open `frontend` in HBuilderX and run it to the desired target. The backend uses port `8080`; update the frontend API base URL if the backend runs elsewhere.

Hibernate is configured with `ddl-auto=update`, so the core tables are created on first startup. Create an account normally, then set its `role` column to `ADMIN` in MySQL to use task publishing and review features.

## Main Flow

```text
Login -> JWT authentication -> submit task and proof -> administrator review
      -> approve and award points / reject with feedback -> statistics and leaderboard
```

## Security Notes

No real database password or production JWT secret is committed. Configure these values through environment variables before running the backend.
