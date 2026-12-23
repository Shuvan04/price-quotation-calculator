# Price Quotation Calculator

A web app that works out a customer's price from quantity, customer type and discount rules, and reports profit on imported sales. Java 21, Servlets, JSP, JDBC, MySQL, JSON REST API.

## How a price is worked out

The quantity discount comes first, then the customer discount on what is left. Amounts are rounded to 2 decimals (half up) at each step.

| Step | Amount |
| --- | --- |
| 120 units × ₹500 | ₹60,000 |
| Quantity discount of 10% (100 units or more) | ₹54,000 |
| Dealer discount of 5% on what's left | ₹51,300 |

The rules live in the `quantity_discounts` and `customer_type_discounts` tables.

## Run it

You need JDK 21, Maven and a running MySQL 8 or newer.

```bash
mysql -u root -e "CREATE DATABASE quotes"
cat db/schema.sql db/seed.sql | mysql -u root quotes
mvn package cargo:run
```

Then open http://localhost:8080/quote/. Set `DB_URL`, `DB_USER` and `DB_PASSWORD` if your MySQL differs from `jdbc:mysql://localhost:3306/quotes`, `root`, no password. Use `-Dservlet.port=9090` if port 8080 is busy.

## REST API

| Request | Result |
| --- | --- |
| `GET /api/quote?productId=1&customerId=1&quantity=120` | Price without saving |
| `POST /api/quotes` | Price and save |
| `GET /api/quotes/{id}` | A saved quote |
| `GET /api/margins` | Profit by product and by customer |

```bash
curl -X POST http://localhost:8080/quote/api/quotes \
  -H 'Content-Type: application/json' \
  -d '{"productId":1,"customerId":1,"quantity":120}'
```

## Sales import and margin report

On the **Sales & margins** page:

- **CSV**: upload a file with the columns `sale_ref,sold_on,product,customer,quantity,unit_price`. Try `samples/sales.csv`.
- **REST API**: pulls a JSON array from `SALES_API_URL`. Without that variable it reads the bundled `sample-sales.json`.

`unit_price` is the price actually charged per unit. Products and customers are matched by name. A `sale_ref` already stored is skipped, so importing twice is safe. Bad rows are listed with a reason and the rest are imported. The product's cost price is copied onto each sale at import time.

Profit = units × (unit price − unit cost). Margin = profit ÷ revenue.

## Tests

`mvn test` runs the unit tests. `mvn verify` with `DB_URL` set also starts Tomcat and tests the app against MySQL; use a database freshly loaded from `db/`, because the tests write to it. GitHub Actions runs `mvn verify` on every push.

## Not included

There is no login, so do not put it on a public server as it is.
