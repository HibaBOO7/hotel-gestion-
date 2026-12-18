CREATE USER 'hotelia'@'localhost' IDENTIFIED BY RANDOM PASSWORD;
GRANT SELECT, INSERT, UPDATE, DELETE ON hotel_management.* TO 'hotelia'@'localhost';