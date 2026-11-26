USE vehicle_service_db;

CREATE TABLE IF NOT EXISTS Admin (
    admin_id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_text VARCHAR(100) NOT NULL
);

INSERT INTO Admin (username, password_text)
VALUES ('admin', 'admin123')
ON DUPLICATE KEY UPDATE username = username;