-- Database Schema for Expense Sharing App
-- Creates tables and inserts sample data

CREATE DATABASE IF NOT EXISTS expense_splitter;
USE expense_splitter;

-- Dropping tables in reverse order of dependencies to avoid foreign key errors
DROP TABLE IF EXISTS settlements;
DROP TABLE IF EXISTS recurring_splits;
DROP TABLE IF EXISTS recurring_expenses;
DROP TABLE IF EXISTS expense_splits;
DROP TABLE IF EXISTS expenses;
DROP TABLE IF EXISTS exchange_rates;
DROP TABLE IF EXISTS group_members;
DROP TABLE IF EXISTS expense_groups;
DROP TABLE IF EXISTS users;
DROP TABLE IF EXISTS categories;
DROP TABLE IF EXISTS currencies;


-- 1. Users Table
CREATE TABLE users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL, -- BCrypt hash
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 2. Currencies Table
CREATE TABLE currencies (
    code VARCHAR(3) PRIMARY KEY, -- e.g., 'USD', 'EUR'
    name VARCHAR(50) NOT NULL,
    symbol VARCHAR(5)
);

-- 3. Categories Table
CREATE TABLE categories (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    color VARCHAR(7),
    icon_literal VARCHAR(50)
);

-- 4. Exchange Rates Table
CREATE TABLE exchange_rates (
    id INT AUTO_INCREMENT PRIMARY KEY,
    from_currency VARCHAR(3) NOT NULL,
    to_currency VARCHAR(3) NOT NULL,
    rate DECIMAL(10, 6) NOT NULL, -- Precision for rates
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (from_currency) REFERENCES currencies(code),
    FOREIGN KEY (to_currency) REFERENCES currencies(code),
    UNIQUE KEY unique_rate (from_currency, to_currency)
);

-- 5. Expense Groups Table (Renamed from 'groups')
CREATE TABLE expense_groups (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    base_currency VARCHAR(3) NOT NULL,
    created_by INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (base_currency) REFERENCES currencies(code),
    FOREIGN KEY (created_by) REFERENCES users(id)
);

-- 6. Group Members Table
CREATE TABLE group_members (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL,
    user_id INT NOT NULL,
    joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (group_id) REFERENCES expense_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    UNIQUE KEY unique_member (group_id, user_id)
);

-- 7. Expenses Table
CREATE TABLE expenses (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    amount DECIMAL(19, 4) NOT NULL, -- Specific amount in original currency
    currency VARCHAR(3) NOT NULL,
    converted_amount DECIMAL(19, 4), -- Amount in group base currency
    paid_by INT NOT NULL,
    category_id INT,
    expense_date DATE NOT NULL,
    is_recurring BOOLEAN DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (group_id) REFERENCES expense_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (currency) REFERENCES currencies(code),
    FOREIGN KEY (paid_by) REFERENCES users(id),
    FOREIGN KEY (category_id) REFERENCES categories(id)
);

-- 8. Expense Splits Table (Shares)
-- Stores calculated amount for each user, not percentage.
CREATE TABLE expense_splits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    expense_id INT NOT NULL,
    user_id INT NOT NULL,
    share_amount DECIMAL(19, 4) NOT NULL, -- How much this user owes for this expense
    FOREIGN KEY (expense_id) REFERENCES expenses(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 9. Recurring Expenses Template Table
CREATE TABLE recurring_expenses (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL,
    title VARCHAR(100) NOT NULL,
    amount DECIMAL(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    paid_by INT NOT NULL,
    category_id INT,
    frequency ENUM('DAILY', 'WEEKLY', 'MONTHLY', 'YEARLY') NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE,
    next_occurrence DATE,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (group_id) REFERENCES expense_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (currency) REFERENCES currencies(code),
    FOREIGN KEY (paid_by) REFERENCES users(id),
    FOREIGN KEY (category_id) REFERENCES categories(id)
);

-- 10. Recurring Expense Splits Table (Templates)
-- For recurring expenses, we might store percentages if the amount varies, 
-- but usually for fixed recurring expenses, we can store amounts or equal split logic.
-- To keep it simple, let's assume recurring splits are also defined by amounts or implicitly equal.
-- Implementing a simple split mapping here.
CREATE TABLE recurring_splits (
    id INT AUTO_INCREMENT PRIMARY KEY,
    recurring_id INT NOT NULL,
    user_id INT NOT NULL,
    share_amount DECIMAL(19, 4), -- Optional: if null, assume equal split
    FOREIGN KEY (recurring_id) REFERENCES recurring_expenses(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id)
);

-- 11. Settlements Table
CREATE TABLE settlements (
    id INT AUTO_INCREMENT PRIMARY KEY,
    group_id INT NOT NULL,
    payer_id INT NOT NULL, -- The person paying back
    payee_id INT NOT NULL, -- The person receiving money
    amount DECIMAL(19, 4) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    settled_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (group_id) REFERENCES expense_groups(id) ON DELETE CASCADE,
    FOREIGN KEY (payer_id) REFERENCES users(id),
    FOREIGN KEY (payee_id) REFERENCES users(id),
    FOREIGN KEY (currency) REFERENCES currencies(code)
);

-- =============================================
-- SAMPLE DATA
-- =============================================

-- CURRENCIES
INSERT INTO currencies (code, name, symbol) VALUES 
('USD', 'US Dollar', '$'),
('EUR', 'Euro', '€'),
('GBP', 'British Pound', '£'),
('MAD', 'Moroccan Dirham', 'MAD');

-- CATEGORIES
INSERT INTO categories (name, icon_literal, color) VALUES
('Food & Dining', 'fas-utensils', '#FF6B6B'),
('Transportation', 'fas-car', '#4ECDC4'),
('Shopping', 'fas-shopping-bag', '#95E1D3'),
('Entertainment', 'fas-film', '#FFA07A'),
('Utilities', 'fas-bolt', '#DDA15E'),
('Healthcare', 'fas-heartbeat', '#BC6C25'),
('Other', 'fas-ellipsis-h', '#9B9B9B');

-- USERS (Password: 'password123' - hash would be generated by app usually, putting placeholder here)
-- In a real scenario, use actual BCrypt hashes. 
-- For this script to be runnable immediately, I'll use a placeholder or plain text that the app handles specially? 
-- No, the app expects BCrypt. I will use a known BCrypt hash for 'password123':
-- $2a$10$wWk1... (This is just an example, I will use a generated one or the app registers them)
-- Let's just create users and let the app handle registration for real usage, 
-- but for data population we can simulate.
INSERT INTO users (username, email, password_hash) VALUES 
('Alice', 'alice@example.com', '$2a$10$EwD.O/X/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W'), -- Placeholder hash
('Bob', 'bob@example.com', '$2a$10$EwD.O/X/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W'),
('Charlie', 'charlie@example.com', '$2a$10$EwD.O/X/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W/W.W');

-- EXCHANGE RATES (Sample)
INSERT INTO exchange_rates (from_currency, to_currency, rate) VALUES 
('USD', 'EUR', 0.92),
('GBP', 'EUR', 1.16),
('EUR', 'EUR', 1.00),
('MAD', 'EUR', 0.092);

-- GROUPS
INSERT INTO expense_groups (name, description, base_currency, created_by) VALUES 
('Europe Trip', 'Summer vacation 2026', 'EUR', 1);

-- GROUP MEMBERS
INSERT INTO group_members (group_id, user_id) VALUES 
(1, 1), -- Alice
(1, 2), -- Bob
(1, 3); -- Charlie

-- EXPENSES (Sample from User Request)
-- 1. Alice paid 60€ for restaurant (Split 3 ways: 20 each)
INSERT INTO expenses (group_id, title, amount, currency, converted_amount, paid_by, category_id, expense_date) 
VALUES (1, 'Restaurant Paris', 60.00, 'EUR', 60.00, 1, 1, CURDATE());

INSERT INTO expense_splits (expense_id, user_id, share_amount) VALUES 
(LAST_INSERT_ID(), 1, 20.00),
(LAST_INSERT_ID(), 2, 20.00),
(LAST_INSERT_ID(), 3, 20.00);

-- 2. Bob paid $100 for museum tickets (USD to EUR 0.92 -> ~92€) (Split 3 ways: 30.66 each)
INSERT INTO expenses (group_id, title, amount, currency, converted_amount, paid_by, category_id, expense_date) 
VALUES (1, 'Museum Tickets', 100.00, 'USD', 92.00, 2, 4, CURDATE());

INSERT INTO expense_splits (expense_id, user_id, share_amount) VALUES 
(LAST_INSERT_ID(), 1, 30.66),
(LAST_INSERT_ID(), 2, 30.67), -- Adjust for rounding
(LAST_INSERT_ID(), 3, 30.67);

-- 3. Charlie paid £50 for transport (GBP to EUR 1.16 -> ~58€) (Split 3 ways: 19.33 each)
INSERT INTO expenses (group_id, title, amount, currency, converted_amount, paid_by, category_id, expense_date) 
VALUES (1, 'Transport London', 50.00, 'GBP', 58.00, 3, 2, CURDATE());

INSERT INTO expense_splits (expense_id, user_id, share_amount) VALUES 
(LAST_INSERT_ID(), 1, 19.33),
(LAST_INSERT_ID(), 2, 19.33),
(LAST_INSERT_ID(), 3, 19.34); -- Adjust for rounding

-- 4. Recurring: Bob pays 30€ monthly subscription (starts last month)
INSERT INTO recurring_expenses (group_id, title, amount, currency, paid_by, category_id, frequency, start_date, next_occurrence) 
VALUES (1, 'Group Subscription', 30.00, 'EUR', 2, 6, 'MONTHLY', DATE_SUB(CURDATE(), INTERVAL 1 MONTH), CURDATE());

