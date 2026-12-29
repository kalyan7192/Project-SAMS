# Student Attendance Management System (SAMS)

A full-stack web application for managing college attendance, built with **Java 21**, **Spring Boot 3**, **MongoDB Atlas**, **Spring Security**, and **Thymeleaf**.

## Features

- **Role-Based Portal**: Separate dashboards and permissions for **Admin**, **Teacher**, and **Student** accounts.
- **Academic Management**: Manage students, teachers, classes, subjects, timetables, and holidays.
- **Attendance Tracking**: Daily marking (`PRESENT`, `ABSENT`, `LATE`), editing with audit history, and automatic percentage calculation excluding holidays and approved leaves.
- **QR Code Attendance**: Time-limited QR check-in powered by **ZXing** with camera scanning and short-code fallback.
- **Leave Workflow & Alerts**: Student leave requests with approval workflow, monthly attendance calendar, low-attendance alerts, and in-app notifications.
- **Analytics & Reports**: Database-backed charts (**Chart.js**), printable PDF reports (**OpenPDF**), and Excel exports (**Apache POI**).
- **Modern UI**: Responsive **Bootstrap 5** interface with light/dark theme toggle.

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4, Spring MVC, Spring Security, Spring Data MongoDB, Bean Validation
- **Frontend**: Thymeleaf, HTML5, CSS3, Bootstrap 5, Chart.js
- **Libraries**: ZXing (QR), OpenPDF (PDF), Apache POI (Excel)
- **Database**: MongoDB Atlas
- **Build & Test**: Maven, JUnit 5, Mockito, MockMvc

## Prerequisites

- **Java 21+**
- **Maven 3.9+**
- **MongoDB Atlas** cluster (or compatible MongoDB instance)

## Configuration

All secrets and database credentials are supplied via environment variables — nothing is hardcoded in the repository.

1. Copy the template file:
   ```bash
   cp .env.example .env
   ```
2. Fill in your MongoDB connection string and database name in `.env`:
   ```bash
   MONGODB_URI="<your-mongodb-connection-uri>"
   MONGODB_DATABASE="<your-database-name>"
   ```
3. Ensure your IP address is allowed in your MongoDB Atlas Network Access settings.

## Running the Project

### Using Maven

```bash
set -a && source .env && set +a
mvn spring-boot:run
```

### Using Helper Scripts

- **macOS / Linux**: `./run.sh`
- **Windows**: `run.bat`

### Using VS Code

1. Open the project folder in VS Code.
2. Install the recommended Java and Spring Boot extensions.
3. Configure your environment file and launch with **F5** (Run and Debug).

### First-Run Setup

Open `http://localhost:8080` in your browser. If no administrator exists yet, the app opens a one-time setup page to create the first Admin account securely, then disables that page automatically.

_(Optional sample data is disabled by default and is only loaded if you explicitly activate the `seed` Spring profile with `SAMS_DEMO_PASSWORD` set, or use the admin settings page on an empty dataset.)_

## Running Tests

```bash
mvn test
```

## Documentation

- [Project Documentation](docs/COLLEGE_PROJECT_DOCUMENTATION.md)
- [MongoDB Indexes Reference](docs/MONGODB_INDEXES.md)

## Security Notes

- Never commit `.env`, credential files, or database URIs.
- Always configure strong unique passwords via environment variables or the first-run setup flow.
