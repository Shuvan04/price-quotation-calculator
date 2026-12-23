-- The app runs this when it starts, so it must be safe to run again on an existing database.
CREATE TABLE IF NOT EXISTS products (
  id         INT AUTO_INCREMENT PRIMARY KEY,
  name       VARCHAR(100)  NOT NULL UNIQUE,
  unit_price DECIMAL(12,2) NOT NULL CHECK (unit_price > 0),
  cost_price DECIMAL(12,2) NOT NULL CHECK (cost_price >= 0)
);

CREATE TABLE IF NOT EXISTS customer_type_discounts (
  customer_type VARCHAR(20)  PRIMARY KEY,
  percent       DECIMAL(5,2) NOT NULL CHECK (percent BETWEEN 0 AND 100)
);

CREATE TABLE IF NOT EXISTS customers (
  id            INT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(100) NOT NULL UNIQUE,
  customer_type VARCHAR(20)  NOT NULL,
  FOREIGN KEY (customer_type) REFERENCES customer_type_discounts (customer_type)
);

CREATE TABLE IF NOT EXISTS quantity_discounts (
  min_quantity INT          PRIMARY KEY CHECK (min_quantity > 0),
  percent      DECIMAL(5,2) NOT NULL CHECK (percent BETWEEN 0 AND 100)
);

-- Prices and percentages are copied in, so old quotes keep their numbers when rules change.
CREATE TABLE IF NOT EXISTS quotes (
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
CREATE TABLE IF NOT EXISTS sales (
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

-- Only a keyed hash of each login cookie is kept, so this table cannot be used to log in.
CREATE TABLE IF NOT EXISTS logins (
  token_hash CHAR(64)  PRIMARY KEY,
  expires_at TIMESTAMP NOT NULL
);
