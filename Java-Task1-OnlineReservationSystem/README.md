# OIBSIP
# Online Reservation System

A desktop train reservation system built with Java Swing, JDBC and SQLite.
**Oasis Infobyte Internship (OIBSIP), Task 1**

## Features
- Login with username and password; invalid credentials are refused
- Ticket booking with the train name filled in from the train number
- Auto-generated 10-digit PNR and a booking confirmation dialog
- Cancellation by PNR, with full details and an "Are you sure?" prompt
- Validation of required fields, numeric train number and journey date
- `PreparedStatement` queries to prevent SQL injection

## Tech Stack
Java 17+, Swing, JDBC, SQLite, Maven

## How to Run
Open the folder in IntelliJ IDEA as a Maven project and run `App`, or use:

    mvn compile exec:java

The database is created automatically on the first run.

**Demo login:** `admin` / `admin123`
**Sample trains:** 12627, 12639, 12007, 12951, 12301

## Screenshots
### Login
[Login](https://claude.ai/api/dcd73082-5317-4072-b867-d7176837e0f1/files/c8300aa3-59ca-4683-8a21-ccab9186340a/preview)
### Reservation
[Reservation](https://claude.ai/api/dcd73082-5317-4072-b867-d7176837e0f1/files/535fd402-09b2-4e82-b4b8-28cccee7bc47/preview)
### Booking Confirmation
[Confirmation](https://claude.ai/api/dcd73082-5317-4072-b867-d7176837e0f1/files/d07e975a-c0a1-4f16-bc60-35357cf9301f/preview)
### Cancellation
[Cancellation](https://claude.ai/api/dcd73082-5317-4072-b867-d7176837e0f1/files/5407d456-55f2-43b8-9e9d-b3bf9f0721a8/preview)

## Project Structure
    src/main/java/App.java        Screens and validation
    src/main/java/Database.java   Database operations
    pom.xml                       Dependencies
