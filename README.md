# Approval Workflow (No Auth)

Spring Boot application scaffold for an approval workflow.

## Requirements

- Java 21
- Docker Compose (for local MongoDB)

## Run MongoDB

```shell
docker compose up -d
```

The application connects to `mongodb://localhost:27017/approval_flow_db` by default.

## Run the application

```shell
./mvnw spring-boot:run
```

On Windows, run `mvnw.cmd spring-boot:run`.
