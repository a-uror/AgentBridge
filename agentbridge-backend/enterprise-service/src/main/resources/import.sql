INSERT INTO Customer (id, name, email, version) VALUES (1, 'Alice Kamau', 'alice@example.com', 0);
INSERT INTO Customer (id, name, email, version) VALUES (2, 'Brian Otieno', 'brian@example.com', 0);
INSERT INTO Customer (id, name, email, version) VALUES (3, 'Carol Mwangi', 'carol@example.com', 0);

INSERT INTO Orders (id, customer_name, item, quantity, price, status, created_at, updated_at, version) VALUES (1001, 'Alice Kamau', 'Laptop', 1, 1200.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_name, item, quantity, price, status, created_at, updated_at, version) VALUES (1002, 'Brian Otieno', 'Monitor', 2, 450.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_name, item, quantity, price, status, created_at, updated_at, version) VALUES (1003, 'Carol Mwangi', 'Keyboard', 3, 75.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_name, item, quantity, price, status, created_at, updated_at, version) VALUES (1004, 'Alice Kamau', 'Webcam', 1, 95.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_name, item, quantity, price, status, created_at, updated_at, version) VALUES (1005, 'Brian Otieno', 'USB Hub', 2, 35.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
