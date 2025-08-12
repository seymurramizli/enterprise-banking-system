CREATE TABLE accounts (
                          id UUID PRIMARY KEY,
                          account_number VARCHAR(50) UNIQUE NOT NULL,
                          balance NUMERIC(19,4) NOT NULL DEFAULT 0,
                          currency VARCHAR(10) NOT NULL,
                          type VARCHAR(50) NOT NULL,
                          status VARCHAR(50) NOT NULL,
                          customer_id UUID NOT NULL,
                          version INTEGER NOT NULL DEFAULT 0,
                          created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE users (
                       id UUID PRIMARY KEY,
                       username VARCHAR(255) UNIQUE NOT NULL,
                       email VARCHAR(255) UNIQUE NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                       updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE user_roles (
                            user_id UUID NOT NULL,
                            role VARCHAR(50) NOT NULL,
                            FOREIGN KEY (user_id) REFERENCES users(id),
                            PRIMARY KEY (user_id, role)
);

CREATE TABLE refresh_tokens (
                                id UUID PRIMARY KEY,
                                token VARCHAR(255) UNIQUE NOT NULL,
                                expiry_date TIMESTAMP NOT NULL,
                                user_id UUID NOT NULL,
                                status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
                                replaced_by_token_id UUID REFERENCES refresh_tokens(id),
                                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE TABLE customers (
                           id UUID PRIMARY KEY,
                           full_name VARCHAR(255) NOT NULL,
                           email VARCHAR(255) UNIQUE NOT NULL,
                           phone_number VARCHAR(20) NOT NULL,
                           date_of_birth DATE NOT NULL,
                           status VARCHAR(50) NOT NULL,
                           kyc_status VARCHAR(50) NOT NULL,
                           created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE transactions (
                              id UUID PRIMARY KEY,
                              from_account_id UUID NOT NULL,
                              to_account_id UUID NOT NULL,
                              amount NUMERIC(19,4) NOT NULL,
                              currency VARCHAR(10) NOT NULL,
                              transaction_type VARCHAR(50) NOT NULL,
                              fx_fee NUMERIC(19,4),
                              exchange_rate NUMERIC(19,8),
                              transaction_date TIMESTAMP WITH TIME ZONE NOT NULL,
                              status VARCHAR(50) NOT NULL,
                              reference_id UUID,
                              created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE audit_logs (
                            id UUID PRIMARY KEY,
                            actor VARCHAR(255) NOT NULL,
                            action_type VARCHAR(100) NOT NULL,
                            entity_id VARCHAR(255) NOT NULL,
                            timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
                            result VARCHAR(50) NOT NULL,
                            details TEXT,
                            created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);