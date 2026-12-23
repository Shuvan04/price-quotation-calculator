-- Sample data. The app loads it once, into an empty database.
INSERT INTO customer_type_discounts (customer_type, percent) VALUES ('RETAIL', 0), ('DEALER', 5);
INSERT INTO quantity_discounts (min_quantity, percent) VALUES (100, 10);
INSERT INTO products (name, unit_price, cost_price) VALUES
  ('Steel Bracket', 500.00, 380.00),
  ('Copper Fitting', 120.00, 85.00),
  ('Control Valve', 2400.00, 1900.00),
  ('Wireless Mouse', 500.00, 380.00),
  ('Mechanical Keyboard', 1500.00, 1150.00),
  ('Wi-Fi Router', 2200.00, 1750.00);
INSERT INTO customers (name, customer_type) VALUES
  ('Asha Traders', 'DEALER'),
  ('Ravi Kumar', 'RETAIL'),
  ('Metro Supplies', 'DEALER');
