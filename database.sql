-- Vehicle Service Management System - MySQL DBMS
-- Run this complete script in MySQL Workbench.

DROP DATABASE IF EXISTS vehicle_service_db;
CREATE DATABASE vehicle_service_db;
USE vehicle_service_db;

CREATE TABLE Customer (
    customer_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL,
    phone CHAR(10) NOT NULL UNIQUE,
    password_text VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_customer_phone CHECK (phone REGEXP '^[0-9]{10}$')
) ENGINE=InnoDB;

CREATE TABLE Vehicle (
    vehicle_id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    registration_no VARCHAR(20) NOT NULL UNIQUE,
    vehicle_type ENUM('Car','Bike','Truck') NOT NULL,
    model VARCHAR(60) NOT NULL,
    age_years INT NOT NULL DEFAULT 0,
    mileage_km INT NOT NULL DEFAULT 0,
    CONSTRAINT chk_vehicle_age CHECK (age_years >= 0),
    CONSTRAINT chk_vehicle_mileage CHECK (mileage_km >= 0),
    CONSTRAINT fk_vehicle_customer FOREIGN KEY (customer_id)
        REFERENCES Customer(customer_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE ServiceType (
    service_id INT AUTO_INCREMENT PRIMARY KEY,
    service_name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(255),
    base_price DECIMAL(10,2) NOT NULL,
    CONSTRAINT chk_service_price CHECK (base_price >= 0)
) ENGINE=InnoDB;

CREATE TABLE ServiceCenter (
    center_id INT AUTO_INCREMENT PRIMARY KEY,
    center_name VARCHAR(120) NOT NULL,
    center_type ENUM('PRIVATE','AUTHORIZED') NOT NULL,
    brand_name VARCHAR(80) NULL,
    location VARCHAR(150) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE CenterService (
    center_id INT NOT NULL,
    service_id INT NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    parts_type VARCHAR(80) NOT NULL,
    estimated_life_months INT NOT NULL DEFAULT 0,
    warranty_months INT NOT NULL DEFAULT 0,
    PRIMARY KEY (center_id, service_id),
    CONSTRAINT chk_center_price CHECK (price >= 0),
    CONSTRAINT chk_center_life CHECK (estimated_life_months >= 0),
    CONSTRAINT chk_center_warranty CHECK (warranty_months >= 0),
    CONSTRAINT fk_cs_center FOREIGN KEY (center_id) REFERENCES ServiceCenter(center_id) ON DELETE CASCADE,
    CONSTRAINT fk_cs_service FOREIGN KEY (service_id) REFERENCES ServiceType(service_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE ServiceBooking (
    booking_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    service_center_id INT NULL,
    appointment_date DATE NOT NULL,
    booking_status ENUM('BOOKED','CONFIRMED','COMPLETED','CANCELLED') NOT NULL DEFAULT 'BOOKED',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES Vehicle(vehicle_id),
    CONSTRAINT fk_booking_center FOREIGN KEY (service_center_id)
        REFERENCES ServiceCenter(center_id)
) ENGINE=InnoDB;

CREATE TABLE BookingService (
    booking_id INT NOT NULL,
    service_id INT NOT NULL,
    agreed_price DECIMAL(10,2) NOT NULL,
    PRIMARY KEY (booking_id, service_id),
    CONSTRAINT chk_agreed_price CHECK (agreed_price >= 0),
    CONSTRAINT fk_bs_booking FOREIGN KEY (booking_id)
        REFERENCES ServiceBooking(booking_id) ON DELETE CASCADE,
    CONSTRAINT fk_bs_service FOREIGN KEY (service_id)
        REFERENCES ServiceType(service_id)
) ENGINE=InnoDB;

CREATE TABLE Payment (
    payment_id INT AUTO_INCREMENT PRIMARY KEY,
    booking_id INT NOT NULL UNIQUE,
    amount DECIMAL(10,2) NOT NULL,
    payment_method VARCHAR(30) NOT NULL,
    payment_status ENUM('PAID','REFUNDED') NOT NULL DEFAULT 'PAID',
    paid_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_payment_amount CHECK (amount >= 0),
    CONSTRAINT fk_payment_booking FOREIGN KEY (booking_id)
        REFERENCES ServiceBooking(booking_id)
) ENGINE=InnoDB;

CREATE TABLE ServiceHistory (
    history_id INT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id INT NOT NULL,
    booking_id INT UNIQUE,
    service_date DATE NOT NULL,
    work_description VARCHAR(255) NOT NULL,
    mileage_at_service INT NOT NULL,
    CONSTRAINT chk_history_mileage CHECK (mileage_at_service >= 0),
    CONSTRAINT fk_history_vehicle FOREIGN KEY (vehicle_id)
        REFERENCES Vehicle(vehicle_id),
    CONSTRAINT fk_history_booking FOREIGN KEY (booking_id)
        REFERENCES ServiceBooking(booking_id)
) ENGINE=InnoDB;

CREATE TABLE AuditLog (
    audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    table_name VARCHAR(60) NOT NULL,
    action_name VARCHAR(20) NOT NULL,
    record_id INT,
    action_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    details VARCHAR(255)
) ENGINE=InnoDB;

-- Six trigger types: BEFORE/AFTER INSERT, UPDATE and DELETE.
DELIMITER $$

CREATE TRIGGER trg_history_before_insert
BEFORE INSERT ON ServiceHistory
FOR EACH ROW
BEGIN
    IF NEW.mileage_at_service < 0 THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Service mileage cannot be negative';
    END IF;
END$$

CREATE TRIGGER trg_history_after_insert
AFTER INSERT ON ServiceHistory
FOR EACH ROW
BEGIN
    INSERT INTO AuditLog(table_name, action_name, record_id, details)
    VALUES('ServiceHistory','INSERT',NEW.history_id,NEW.work_description);
END$$

CREATE TRIGGER trg_history_before_update
BEFORE UPDATE ON ServiceHistory
FOR EACH ROW
BEGIN
    IF NEW.mileage_at_service < OLD.mileage_at_service THEN
        SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'Service mileage cannot decrease';
    END IF;
END$$

CREATE TRIGGER trg_history_after_update
AFTER UPDATE ON ServiceHistory
FOR EACH ROW
BEGIN
    INSERT INTO AuditLog(table_name, action_name, record_id, details)
    VALUES('ServiceHistory','UPDATE',NEW.history_id,'Service history updated');
END$$

CREATE TRIGGER trg_history_before_delete
BEFORE DELETE ON ServiceHistory
FOR EACH ROW
BEGIN
    INSERT INTO AuditLog(table_name, action_name, record_id, details)
    VALUES('ServiceHistory','BEFORE DELETE',OLD.history_id,'Record scheduled for deletion');
END$$

CREATE TRIGGER trg_history_after_delete
AFTER DELETE ON ServiceHistory
FOR EACH ROW
BEGIN
    INSERT INTO AuditLog(table_name, action_name, record_id, details)
    VALUES('ServiceHistory','AFTER DELETE',OLD.history_id,'Record deleted');
END$$

DELIMITER ;

-- Ten sample customers (demo password for all: demo123).
INSERT INTO Customer(customer_name, phone, password_text) VALUES
('Aarav Kumar','9000000001','demo123'),
('Ananya Reddy','9000000002','demo123'),
('Vihaan Sharma','9000000003','demo123'),
('Diya Rao','9000000004','demo123'),
('Ishaan Verma','9000000005','demo123'),
('Saanvi Patel','9000000006','demo123'),
('Aditya Singh','9000000007','demo123'),
('Myra Gupta','9000000008','demo123'),
('Arjun Nair','9000000009','demo123'),
('Kavya Iyer','9000000010','demo123');

INSERT INTO Vehicle(customer_id, registration_no, vehicle_type, model, age_years, mileage_km) VALUES
(1,'TS09AB1001','Car','Swift',4,42000),
(2,'TS09AB1002','Bike','Activa',3,18000),
(3,'TS09AB1003','Car','Baleno',2,22000),
(4,'TS09AB1004','Truck','Tata Ace',6,92000),
(5,'TS09AB1005','Bike','Pulsar',5,51000),
(6,'TS09AB1006','Car','i20',3,33000),
(7,'TS09AB1007','Car','Creta',1,12000),
(8,'TS09AB1008','Bike','Jupiter',2,9000),
(9,'TS09AB1009','Truck','407',7,120000),
(10,'TS09AB1010','Car','Venue',2,27000);

INSERT INTO ServiceType(service_name, description, base_price) VALUES
('General Service','Periodic inspection and maintenance',1800.00),
('Oil Change','Engine oil and filter replacement',1200.00),
('Brake Inspection','Brake pads, discs and fluid check',900.00),
('Engine Tune-up','Engine performance inspection',1500.00),
('Battery Test','Battery and alternator test',500.00),
('Wheel Alignment','Wheel alignment and balancing',800.00),
('Cooling System Service','Coolant and radiator inspection',1100.00),
('Clutch Inspection','Clutch operation inspection',950.00),
('AC Service','Air conditioning inspection',1300.00),
('Full Vehicle Inspection','Comprehensive vehicle inspection',2200.00);

-- Sample service centers and comparison quotations (academic demo data).
INSERT INTO ServiceCenter(center_name, center_type, brand_name, location) VALUES
('City Multi-brand Auto Care','PRIVATE',NULL,'Hyderabad'),
('QuickFix Vehicle Works','PRIVATE',NULL,'Hyderabad'),
('Maruti Suzuki Authorised Service','AUTHORIZED','Swift','Hyderabad'),
('Hyundai Authorised Service','AUTHORIZED','i20','Hyderabad'),
('Tata Motors Authorised Service','AUTHORIZED','Tata Ace','Hyderabad'),
('Honda Authorised Service','AUTHORIZED','Activa','Hyderabad'),
('Bajaj Authorised Service','AUTHORIZED','Pulsar','Hyderabad');

-- Prices, warranty and estimated repair life are illustrative sample values.
-- Admin should replace them with actual quotations for each vehicle/service.
INSERT INTO CenterService(center_id, service_id, price, parts_type, estimated_life_months, warranty_months)
SELECT sc.center_id, st.service_id,
       CASE WHEN sc.center_type='PRIVATE' THEN st.base_price * 0.85 ELSE st.base_price * 1.35 END,
       CASE WHEN sc.center_type='PRIVATE' THEN 'Aftermarket / compatible' ELSE 'Genuine OEM' END,
       CASE WHEN sc.center_type='PRIVATE' THEN 24 ELSE 36 END,
       CASE WHEN sc.center_type='PRIVATE' THEN 3 ELSE 12 END
FROM ServiceCenter sc CROSS JOIN ServiceType st;

-- Example service history and one audit row generated by the AFTER INSERT trigger.
INSERT INTO ServiceHistory(vehicle_id, booking_id, service_date, work_description, mileage_at_service)
VALUES (1, NULL, '2026-01-15', 'Oil and filter change', 38000);

-- Useful queries for DBMS demonstration.
-- SELECT * FROM Customer;
-- SELECT * FROM Vehicle;
-- SELECT * FROM ServiceType;
-- SELECT * FROM ServiceBooking;
-- SELECT * FROM BookingService;
-- SELECT * FROM Payment;
-- SELECT * FROM ServiceHistory;
-- SELECT * FROM AuditLog;
-- SHOW TRIGGERS;
