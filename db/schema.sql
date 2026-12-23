-- Run against an empty database, e.g. mysql -u root quotes < db/schema.sql
CREATE TABLE products (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(100)  NOT NULL UNIQUE,
  unit_price DECIMAL(12,2) NOT NULL CHECK (unit_price > 0),
  cost_price DECIMAL(12,2) NOT NULL CHECK (cost_price >= 0)
);

CREATE TABLE customers (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL UNIQUE,
  customer_type VARCHAR(20)  NOT NULL
);

CREATE TABLE customer_type_discounts (
  customer_type VARCHAR(20)  PRIMARY KEY,
  percent       DECIMAL(5,2) NOT NULL CHECK (percent BETWEEN 0 AND 100)
);

ALTER TABLE customers
  ADD FOREIGN KEY (customer_type) REFERENCES customer_type_discounts (customer_type);

CREATE TABLE quantity_discounts (
  min_quantity INT          PRIMARY KEY CHECK (min_quantity > 0),
  percent      DECIMAL(5,2) NOT NULL CHECK (percent BETWEEN 0 AND 100)
);

-- Prices and percentages are copied in, so old quotes keep their numbers when rules change.
CREATE TABLE quotes (
  id                        BIGINT AUTO_INCREMENT PRIMARY KEY,
  product_id                INT           NOT NULL,
  customer_id               INT           NOT NULL,
  quantity                  INT           NOT NULL,
  unit_price                DECIMAL(12,2) NOT NULL,
  subtotal                  DECIMAL(16,2) NOT NULL,
  quantity_discount_percent DECIMAL(5,2)  NOT NULL,
  after_quantity_discount   DECIMAL(16,2) NOT NULL,
  customer_discount_percent DECIMAL(5,2)  NOT NULL,
  final_price               DECIMAL(16,2) NOT NULL,
  created_at                TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (product_id) REFERENCES products (id),
  FOREIGN KEY (customer_id) REFERENCES customers (id)
);

-- sale_ref is unique so importing the same file or feed twice adds nothing.
CREATE TABLE sales (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  sale_ref    VARCHAR(50)   NOT NULL UNIQUE,
  sold_on     DATE          NOT NULL,
  product_id  INT           NOT NULL,
  customer_id INT           NOT NULL,
  quantity    INT           NOT NULL CHECK (quantity > 0),
  unit_price  DECIMAL(12,2) NOT NULL CHECK (unit_price >= 0),
  unit_cost   DECIMAL(12,2) NOT NULL,
  FOREIGN KEY (product_id) REFERENCES products (id),
  FOREIGN KEY (customer_id) REFERENCES customers (id)
);
