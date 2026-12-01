-- Users
INSERT INTO customers (
    first_name,
    last_name,
    user_name,
    password_hash
)
VALUES
('Alice', 'Smith', 'alice', '<HASHED_PASSWORD>'),
('Bob', 'Jones', 'bob', '<HASHED_PASSWORD>'),
('Carol', 'Davis', 'carol', '<HASHED_PASSWORD>');

INSERT INTO employees (
    first_name,
    last_name,
    user_name,
    password_hash
)
VALUES
('Emma', 'Brown', 'ebrown', 'pbkdf2-sha256$210000$vj9hM8I_Kr5ziMQlcedlPw$at0x6PLAq20azuxvYPStHcvGZXiW8l-TaZXfm17mQy8'),
('Mike', 'Wilson', 'mwilson', 'pbkdf2-sha256$210000$dSEOU8hNVveHyW8fpe6fpA$XZUxIFlf0Pt6OGOX6V9TfFGz3lnRCNxGAAJfNrtEd5w');

-- Accounts and starting balances/statuses
INSERT INTO bank_accounts (
    customer_id,
    account_number,
    account_type,
    balance,
    status
)
VALUES
(1,'10000001','CHECKING',950,'ACTIVE'),
(1,'10000002','SAVINGS',4500,'ACTIVE'),
(2,'10000003','CHECKING',1050,'ACTIVE'),
(3,'10000004','CHECKING',900,'FROZEN'),
(3,'10000005','SAVINGS',0,'CLOSED');

-- 
INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance
)
VALUES
(1,'DEPOSIT',1000,1000),
(1,'DEPOSIT',200,1200);

INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance
)
VALUES
(3,'WITHDRAWAL',50,300);

INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance,
    counterparty_account_id
)
VALUES
(1,'TRANSFER_OUT',250,950,3);

INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance,
    counterparty_account_id
)
VALUES
(3, 'TRANSFER_IN', 250, 550, 1);

INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance,
    counterparty_account_id,
    initiated_by_employee_id
)
VALUES
(2,'WIRE_OUT',500,4500,3,1);

INSERT INTO transactions (
    account_id,
    transaction_type,
    amount,
    resulting_balance,
    counterparty_account_id,
    initiated_by_employee_id
)
VALUES
(3, 'WIRE_IN', 500, 1050, 2, 1);
