# Vehicle Service Management System – Java + MySQL

This version replaces the shared fleet table with a **customer-only view**. A customer logs in and can see only their own vehicles and bookings. The database stores all customers' records, but every customer-facing query is filtered using the logged-in `customer_id`.

## Project contents
- `src/main/java/VehicleServiceGUI.java` – Java Swing frontend and JDBC backend.
- `database.sql` – normalized MySQL schema, constraints, sample data and six triggers.
- `pom.xml` – MySQL Connector/J dependency and run configuration.

## 1. Prepare MySQL
1. Install and start MySQL Server and MySQL Workbench.
2. Open `database.sql` in Workbench.
3. Execute the whole script (lightning icon).
4. Confirm that the `vehicle_service_db` schema appears.

The SQL script creates 8 tables: `Customer`, `Vehicle`, `ServiceType`, `ServiceBooking`, `BookingService`, `Payment`, `ServiceHistory`, and `AuditLog`.

## 2. Run in VS Code
1. Install a JDK (17 or later), Maven, and the VS Code Extension Pack for Java.
2. Open the extracted `VehicleServiceDBMS` folder in VS Code.
3. Open Terminal in VS Code and set your MySQL credentials.

macOS zsh example (replace the password with your own):
```bash
export DB_USER=root
export DB_PASSWORD='your_mysql_password'
```
If your MySQL root account has no password, use:
```bash
export DB_USER=root
export DB_PASSWORD=''
```

4. Run:
```bash
mvn clean compile exec:java
```

The first Maven run downloads MySQL Connector/J. Keep internet access enabled for that first dependency download.

## 3. Demo login
The SQL script inserts ten sample customers. Use:
- Phone: `9000000001`
- Password: `demo123`

Other sample phone numbers are `9000000002` through `9000000010`, with the same demo password.

## 4. ER diagram (text representation)
```mermaid
erDiagram
  CUSTOMER ||--o{ VEHICLE : owns
  VEHICLE ||--o{ SERVICE_BOOKING : receives
  SERVICE_BOOKING ||--|{ BOOKING_SERVICE : contains
  SERVICE_TYPE ||--o{ BOOKING_SERVICE : selected_in
  SERVICE_BOOKING ||--o| PAYMENT : has
  VEHICLE ||--o{ SERVICE_HISTORY : records
```

## 5. DBMS topics covered
- **ER model / relationships:** Customer 1:M Vehicle; Customer 1:M ServiceBooking; Vehicle 1:M ServiceBooking; ServiceBooking M:N ServiceType through BookingService; ServiceBooking 1:0..1 Payment; Vehicle 1:M ServiceHistory.
- **Keys and constraints:** primary keys, foreign keys, UNIQUE, NOT NULL, CHECK, ENUM.
- **Records:** ten sample customers, ten sample vehicles, ten service types.
- **Normalization:** 1NF: atomic columns and no repeating groups. 2NF: in `BookingService`, `agreed_price` depends on the complete composite key `(booking_id, service_id)`. 3NF: customer, vehicle, service catalogue, booking, payment and history facts are separated, avoiding transitive dependencies between non-key attributes. BCNF: under the stated rules, every determinant in these relations is a candidate key (for example, `phone` uniquely identifies a customer, `registration_no` uniquely identifies a vehicle, and `service_name` uniquely identifies a service). State these functional dependencies and candidate keys in your report; confirm any extra real-world dependencies with your faculty.
- **Six trigger categories:** BEFORE INSERT, AFTER INSERT, BEFORE UPDATE, AFTER UPDATE, BEFORE DELETE, AFTER DELETE on `ServiceHistory`; audit entries are written to `AuditLog`.
- **Transactions:** Java uses `setAutoCommit(false)`, `commit()` and `rollback()` while creating a booking and while recording payment.

## 6. Important academic / security note
This is a classroom prototype. The sample uses plain-text demo passwords to keep the JDBC demonstration easy to follow. Do not use plain-text passwords in a real application; use salted password hashing and proper authentication. The “AI advisor” is a rule-based demonstration, not a trained AI model or a substitute for a mechanic.

## 7. If connection fails
- Verify MySQL Server is running.
- Verify the schema `vehicle_service_db` exists.
- Verify `DB_USER` and `DB_PASSWORD`.
- Check that Maven can download dependencies.
- Confirm MySQL is listening on port `3306`.
