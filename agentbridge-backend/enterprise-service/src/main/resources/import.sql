-- ─────────────────────────────────────────────────────────────────────────────
-- AgentBridge Enterprise — Kenyan Demo Seed Data
-- 20 customers with realistic Kenyan names and diverse order scenarios
-- ─────────────────────────────────────────────────────────────────────────────

-- Customers (20 realistic Kenyan professionals)
INSERT INTO Customer (id, name, email, version) VALUES (1,  'Wanjiku Kamau',     'w.kamau@safaricomke.co.ke',      0);
INSERT INTO Customer (id, name, email, version) VALUES (2,  'Omondi Otieno',     'o.otieno@equitybank.co.ke',      0);
INSERT INTO Customer (id, name, email, version) VALUES (3,  'Akinyi Adhiambo',   'a.adhiambo@kcbgroup.com',        0);
INSERT INTO Customer (id, name, email, version) VALUES (4,  'Kipchoge Rotich',   'k.rotich@kplc.co.ke',            0);
INSERT INTO Customer (id, name, email, version) VALUES (5,  'Njeri Mwangi',      'n.mwangi@coop bank.co.ke',        0);
INSERT INTO Customer (id, name, email, version) VALUES (6,  'Muthoni Kariuki',   'm.kariuki@nairobiwater.co.ke',   0);
INSERT INTO Customer (id, name, email, version) VALUES (7,  'Odhiambo Okoth',    'o.okoth@kengen.co.ke',           0);
INSERT INTO Customer (id, name, email, version) VALUES (8,  'Chebet Koech',      'c.koech@kenyaairways.com',       0);
INSERT INTO Customer (id, name, email, version) VALUES (9,  'Wafula Wekesa',     'w.wekesa@standardmedia.co.ke',   0);
INSERT INTO Customer (id, name, email, version) VALUES (10, 'Nyambura Githinji', 'n.githinji@nationmedia.com',     0);
INSERT INTO Customer (id, name, email, version) VALUES (11, 'Kimani Ndung''u',   'k.ndungu@britam.com',            0);
INSERT INTO Customer (id, name, email, version) VALUES (12, 'Auma Ochieng',      'a.ochieng@jubileeinsurance.com', 0);
INSERT INTO Customer (id, name, email, version) VALUES (13, 'Mutua Kioko',       'm.kioko@eastafricanbreweries.com', 0);
INSERT INTO Customer (id, name, email, version) VALUES (14, 'Wambui Ngugi',      'w.ngugi@uap-insurance.com',      0);
INSERT INTO Customer (id, name, email, version) VALUES (15, 'Onyango Ouma',      'o.ouma@bamburi.co.ke',           0);
INSERT INTO Customer (id, name, email, version) VALUES (16, 'Chepkemoi Bett',    'c.bett@kenyare.co.ke',           0);
INSERT INTO Customer (id, name, email, version) VALUES (17, 'Maina Karanja',     'm.karanja@centum.co.ke',         0);
INSERT INTO Customer (id, name, email, version) VALUES (18, 'Atieno Awuor',      'a.awuor@transcentury.co.ke',     0);
INSERT INTO Customer (id, name, email, version) VALUES (19, 'Kiplagat Sang',     'k.sang@uchumi.co.ke',            0);
INSERT INTO Customer (id, name, email, version) VALUES (20, 'Wairimu Kamau',     'w.kamau@tuskys.com',             0);

-- Orders — NEW (awaiting processing) - 6 orders
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1001, 1, 'Wanjiku Kamau',   'Dell Latitude 5540 Laptop',        5, 1299.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1002, 3, 'Akinyi Adhiambo', 'HP LaserJet Pro M404dn Printer',   2,  450.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1003, 5, 'Njeri Mwangi',    'Microsoft Surface Pro 9',          3, 1099.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1004, 7, 'Odhiambo Okoth',  'Cisco Catalyst 2960 Switch',       1, 2500.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1005, 9, 'Wafula Wekesa',   'Samsung 55" 4K Smart TV',          4,  799.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1006, 11, 'Kimani Ndung''u','Lenovo ThinkCentre Desktop',       10,  650.00, 'NEW', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

-- Orders — PROCESSING (confirmed, being fulfilled) - 7 orders
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1007, 2, 'Omondi Otieno',     'iPhone 15 Pro Max',                 20, 1199.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1008, 4, 'Kipchoge Rotich',   'APC Smart-UPS 3000VA',              5, 1850.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1009, 6, 'Muthoni Kariuki',   'Logitech MX Master 3S Mouse',       50,   99.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1010, 8, 'Chebet Koech',      'Dell UltraSharp 27" Monitor',       15,  549.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1011, 10, 'Nyambura Githinji','Canon EOS R6 Mark II Camera',       2, 2499.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1012, 12, 'Auma Ochieng',     'Synology DS923+ NAS 4-Bay',         3, 1699.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1013, 14, 'Wambui Ngugi',     'Jabra Evolve2 85 Headset',          25,  349.00, 'PROCESSING', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

-- Orders — SHIPPED (dispatched, in transit) - 5 orders
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1014, 13, 'Mutua Kioko',       'MacBook Pro 16" M3 Max',            8, 3499.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1015, 15, 'Onyango Ouma',      'Epson EcoTank L3250 Printer',       12,  299.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1016, 17, 'Maina Karanja',     'Samsung Galaxy Tab S9 Ultra',       6,  1199.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1017, 19, 'Kiplagat Sang',     'TP-Link Omada EAP660 HD AP',        20,  199.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1018, 1, 'Wanjiku Kamau',      'Sony WH-1000XM5 Headphones',        30,  399.00, 'SHIPPED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

-- Orders — CANCELLED (voided after placement) - 2 orders
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1019, 16, 'Chepkemoi Bett',    'Microsoft Office 365 License',      100,   12.00, 'CANCELLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);
INSERT INTO Orders (id, customer_id, customer_name, item, quantity, price, status, created_at, updated_at, version)
  VALUES (1020, 18, 'Atieno Awuor',      'Adobe Creative Cloud Subscription', 50,   54.99, 'CANCELLED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 0);

-- Made with Bob
