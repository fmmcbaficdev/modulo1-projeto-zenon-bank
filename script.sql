CREATE DATABASE IF NOT EXISTS zenon;
USE zenon;

CREATE TABLE IF NOT EXISTS TRANSACTIONS (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    step INT NOT NULL,
    type ENUM('CASH_IN', 'CASH_OUT', 'DEBIT', 'PAYMENT', 'TRANSFER') NOT NULL,
    amount DECIMAL(18, 2) NOT NULL,
    origin_name VARCHAR(64) NOT NULL,
    origin_old_balance DECIMAL(18, 2) NOT NULL,
    origin_new_balance DECIMAL(18, 2) NOT NULL,
    recipient_name VARCHAR(64) NOT NULL,
    recipient_old_balance DECIMAL(18, 2) NOT NULL,
    recipient_new_balance DECIMAL(18, 2) NOT NULL,
    is_fraud BOOLEAN NOT NULL,
    is_flagged_fraud BOOLEAN NOT NULL,
    INDEX idx_transactions_origin_name (origin_name)
);
