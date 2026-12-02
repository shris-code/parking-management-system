# Parking Management System

A Java desktop application built with **Java Swing, JDBC and SQLite**. It manages vehicle entry, automatic slot allocation, vehicle exit, fee calculation and parking history.

## Features
- Admin-style dashboard with total, available and occupied slots
- Add cars and bikes with vehicle number and owner name
- Automatically allocates the first available parking slot
- Prevents duplicate active entries for the same vehicle
- Vehicle exit with automatic fee calculation
- Stores all entries and completed parking records in SQLite
- Parking history and total collection view

## Technology Stack
- Java 17
- Java Swing (GUI)
- JDBC
- SQLite database
- Maven

## Parking fee rules
- Bike: ₹20 per hour
- Car: ₹40 per hour
- Minimum charge: 1 hour
- Any partial hour is rounded up to the next full hour

These rates are configurable in `ParkingManagementApp.java`.

## Requirements
- JDK 17 or newer
- Maven 3.8+

## Run the project
1. Download and extract this repository.
2. Open a terminal in the project folder.
3. Run:

   ```bash
   mvn clean compile
   mvn exec:java
   ```

The application creates `parking.db` automatically in the project folder on first launch. No separate database setup is needed.

## GitHub upload
Create a new GitHub repository named `parking-management-system`, then run these commands inside the project folder:

```bash
git init
git add .
git commit -m "Add Parking Management System"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/parking-management-system.git
git push -u origin main
```

Replace `YOUR-USERNAME` with your GitHub username.

## Project structure
```text
parking-management-system/
├── pom.xml
├── README.md
└── src/
    └── main/
        └── java/
            └── com/
                └── shrishti/
                    └── parking/
                        └── ParkingManagementApp.java
```

## Notes
This is a student portfolio project. It is a local desktop application, not a deployed multi-user/cloud parking service. The SQLite database is stored locally.
