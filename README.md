# BFHL Qualifier 1 Java Spring Boot Solution

This repository contains the automated Java Spring Boot application built for the **Bajaj Finserv Health (BFHL) Qualifier 1** assignment.

## Student Information
- **Name**: Priyanshi Lakshkar
- **Registration Number**: REG12347 (Odd -> Question 1)
- **Email**: priyanshilakshkar230563@acropolis.in

---

## Project Overview & Architecture
The project is built as a non-interactive, headless console application utilizing Spring Boot. It executes the entire flow automatically on startup using a listener on `ApplicationReadyEvent` and terminates/runs resiliently. 

- **Target Language/Platform**: Java 21, Spring Boot 3.2.5
- **Design Pattern**: Service-oriented startup process with automated retry and exponential backoff mechanisms.
- **REST Client**: Configured `RestTemplate` bean with a 5-second connect timeout and a 10-second read timeout.

---

## Solved SQL Problem (Question 1)

### Problem Statement
Retrieve the highest salary credited to an employee, but only for transactions not executed on the 1st day of any month. Along with the salary, extract the combined full name, current age in years, and department name.

### Solution SQL Query (MySQL Compatible)
```sql
SELECT 
    P.AMOUNT AS SALARY,
    CONCAT(E.FIRST_NAME, ' ', E.LAST_NAME) AS NAME,
    TIMESTAMPDIFF(YEAR, E.DOB, CURDATE()) AS AGE,
    D.DEPARTMENT_NAME
FROM PAYMENTS P
JOIN EMPLOYEE E ON P.EMP_ID = E.EMP_ID
JOIN DEPARTMENT D ON E.DEPARTMENT = D.DEPARTMENT_ID
WHERE DAY(P.PAYMENT_TIME) <> 1
AND P.AMOUNT = (
    SELECT MAX(AMOUNT) 
    FROM PAYMENTS 
    WHERE DAY(PAYMENT_TIME) <> 1
)
```

---

## Build & Run Guidelines

### Compilation & Packaging
To compile the codebase and package the executable JAR:
```bash
# Using the Maven Wrapper script included in the repository
./mvnw clean package -DskipTests
```
This generates the executable JAR at: `target/bfhl-solution.jar`.

### Local Execution
To execute the compiled Spring Boot application:
```bash
java -jar target/bfhl-solution.jar
```

### Running with Docker
A `Dockerfile` is provided in the root directory. To run using Docker:
```bash
# Build the Docker image
docker build -t bfhl-solution .

# Run the Docker container
docker run --name bfhl-solution-container bfhl-solution
```

---

## API Execution Flow
1. **Webhook Generation**: On startup, the service sends a POST request containing candidate details to the BFHL API Gateway.
2. **Token Extraction**: Parses the JSON response to extract the destination `webhook` and JWT `accessToken`.
3. **Resilient SQL Submission**: Automatically POSTs the raw SQL query to the target webhook. Authentication uses the raw JWT directly in the `Authorization` header without the `Bearer ` prefix.
