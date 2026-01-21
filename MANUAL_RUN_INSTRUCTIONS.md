# How to Run the Expense Sharing App

Since the automated setup encountered issues with your system environment, please follow these manual steps.

## 1. Verify Installations
Open a **new** terminal (PowerShell or Command Prompt) and check if you have Java and Maven installed:

```bash
java -version
mvn -version
```

If you see errors, you must install them correctly and **add them to your PATH**.
- **Java**: Re-install [Adoptium JDK 17](https://adoptium.net/) -> Check "Set JAVA_HOME" and "Add to PATH".
- **Maven**: Download steps are tricky. The easiest way is using `winget` then finding where it went, OR downloading the zip from [maven.apache.org](https://maven.apache.org/download.cgi), extracting it to `C:\maven`, and adding `C:\maven\bin` to your System Environment Variables (Path).

## 2. Setup Database
1. Open **MySQL Workbench**.
2. Run the `database_schema.sql` script found in this folder.
3. Update `src/main/java/com/expenseshare/util/DBConnection.java` with your password.

## 3. Build and Run
Once `mvn` and `java` commands work in your terminal:

```bash
cd "C:\Users\lalla merieme\.gemini\antigravity\scratch\ExpenseSplitter"

# Build the app (downloads internet dependencies)
mvn clean package

# Run the app
java -jar target/ExpenseSplitter-1.0-SNAPSHOT.jar
```
