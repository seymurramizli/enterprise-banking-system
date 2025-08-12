ALTER TABLE accounts ADD CONSTRAINT chk_account_status
    CHECK (status IN ('ACTIVE', 'BLOCKED', 'CLOSED'));

ALTER TABLE accounts ADD CONSTRAINT chk_account_type
    CHECK (type IN ('CURRENT', 'SAVINGS', 'CORPORATE'));

ALTER TABLE accounts ADD CONSTRAINT chk_account_currency
    CHECK (currency IN ('AZN', 'USD', 'EUR', 'GBP', 'RUB'));

ALTER TABLE user_roles ADD CONSTRAINT chk_user_role
    CHECK (role IN ('CUSTOMER', 'ADMIN', 'AUDITOR'));

ALTER TABLE refresh_tokens ADD CONSTRAINT chk_refresh_token_status
    CHECK (status IN ('ACTIVE', 'ROTATED', 'REVOKED', 'EXPIRED'));

CREATE INDEX idx_refresh_token ON refresh_tokens(token);
CREATE INDEX idx_refresh_token_user ON refresh_tokens(user_id);

ALTER TABLE customers ADD CONSTRAINT chk_customer_status
    CHECK (status IN ('ACTIVE', 'BLOCKED', 'FRAUD_SUSPECTED'));

ALTER TABLE customers ADD CONSTRAINT chk_kyc_status
    CHECK (kyc_status IN ('PENDING', 'VERIFIED', 'REJECTED'));

ALTER TABLE transactions ADD CONSTRAINT chk_transaction_type
    CHECK (transaction_type IN ('TRANSFER', 'REVERSAL', 'FEE'));

ALTER TABLE transactions ADD CONSTRAINT chk_transaction_status
    CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED', 'REVERSED'));

ALTER TABLE audit_logs ADD CONSTRAINT chk_audit_action_type
    CHECK (action_type IN ('CREATE_CUSTOMER', 'UPDATE_CUSTOMER', 'CHANGE_CUSTOMER_STATUS',
                           'CREATE_ACCOUNT', 'UPDATE_ACCOUNT', 'BLOCK_ACCOUNT', 'CLOSE_ACCOUNT',
                           'TRANSFER', 'REVERSE_TRANSACTION', 'LOGIN', 'LOGOUT', 'FEE'));

ALTER TABLE audit_logs ADD CONSTRAINT chk_audit_result
    CHECK (result IN ('SUCCESS', 'FAILURE'));