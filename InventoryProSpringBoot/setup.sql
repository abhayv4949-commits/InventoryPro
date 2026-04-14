-- InventoryPro Database Setup
-- Run this in MySQL Workbench or command line BEFORE starting the app

CREATE DATABASE IF NOT EXISTS inventory_pro;
USE inventory_pro;

-- Users table (Spring Security + Servlet session auth)
CREATE TABLE IF NOT EXISTS users (
    id       INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50)  NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    role     VARCHAR(20)  NOT NULL DEFAULT 'STAFF'
);

-- Products table (Hibernate @Entity)
CREATE TABLE IF NOT EXISTS products (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    name          VARCHAR(200) NOT NULL,
    category      VARCHAR(100),
    quantity      INT          NOT NULL DEFAULT 0,
    price         DOUBLE       NOT NULL DEFAULT 0,
    reorder_level INT          NOT NULL DEFAULT 10
);

-- Transactions table (Hibernate @Entity)
CREATE TABLE IF NOT EXISTS transactions (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    product_id   INT          NOT NULL,
    type         VARCHAR(10)  NOT NULL,
    quantity     INT          NOT NULL,
    performed_by VARCHAR(50),
    note         VARCHAR(500),
    created_at   DATETIME     DEFAULT CURRENT_TIMESTAMP
);

-- Audit Logs table (Hibernate @Entity)
CREATE TABLE IF NOT EXISTS audit_logs (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50),
    action      VARCHAR(100),
    description VARCHAR(500),
    timestamp   DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- Seed users (plain-text passwords match {noop} encoder in SecurityConfig)
INSERT IGNORE INTO users (username, password, role) VALUES
    ('admin', 'admin123', 'ADMIN'),
    ('staff', 'staff123', 'STAFF');

-- Seed sample products
INSERT IGNORE INTO products (name, category, quantity, price, reorder_level) VALUES
    ('Laptop Pro 15',      'Electronics',  25,  75000.00, 5),
    ('Wireless Mouse',     'Electronics',  80,   1200.00, 15),
    ('Office Chair',       'Furniture',     8,  12000.00, 10),
    ('A4 Paper Ream',      'Stationery',  120,    350.00, 30),
    ('USB-C Hub',          'Electronics',  15,   2500.00, 10),
    ('Standing Desk',      'Furniture',     3,  35000.00,  5),
    ('Mechanical Keyboard','Electronics',  12,   4500.00,  8),
    ('Notebook (Pack 5)',  'Stationery',  200,    180.00, 50);
