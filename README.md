# Expense Sharing App (Java Swing + MySQL)

A desktop application for managing shared expenses.

## Setup Instructions

### Prerequisites
- Java 8+
- MySQL Server
- Maven

### Database Setup
1. Execute `database_schema.sql` in MySQL.
2. Update `src/main/java/com/expenseshare/util/DBConnection.java` with your DB credentials.

### Run
```bash
mvn clean package
java -jar target/ExpenseSplitter-1.0-SNAPSHOT.jar
```

## Features
- User/Group Management
- Multi-currency Expense Tracking
- Debt Simplification
- PDF Export
