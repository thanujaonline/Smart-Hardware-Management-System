# Smart Hardware - Hardware Management System (Spring Boot 3 / Java 21 / MySQL)

## Run
1. Install MySQL, remember the root password.
2. Open this folder (the one containing pom.xml) in IntelliJ. Wait for Maven to finish.
3. Edit src/main/resources/application.properties -> put your MySQL password.
4. Run SmartHardwareApplication, open http://localhost:8080
5. First login: admin@shop.lk / Pass@123  (change it in Settings)

## Accounts
- Customers register themselves at /register.
- Only the ADMIN creates Cashier, Storekeeper and Supplier logins: Admin > User Management
  (or Admin > Suppliers > New supplier, which can also create the supplier's login).

## Reset the database (clean start)
In MySQL Workbench run:  DROP DATABASE smart_hardware_uni;   then start the app again.

## Tests
Right-click src/test > Run Tests.


## Database note (important)
The app now uses its own database, **`sethsiri_hardware`** (created automatically). If an older database with the same table
names but different columns is used, inserts can fail with errors such as `Field 'invoiced' doesn't have a default value` or
`Data truncated for column 'payment_status'`. Use the new database name above, or drop the old tables and let the app recreate them.

## Demo logins (password `Pass@123`)
admin@shop.lk, cashier@shop.lk, storekeeper@shop.lk, customer@shop.lk, supplier@shop.lk.
Turn them off with `app.demo-accounts=false` in `application.properties`.

## Test cards (checkout and Counter Command - validation only, no real charge)
Visa `4111 1111 1111 1111` | Mastercard `5555 5555 5555 4444` | Visa `4242 4242 4242 4242` | Amex `3782 822463 10005` (CVV 4 digits).
Any name, any future expiry month (for example 12/2028), CVV `123`. `4111 1111 1111 1112` is rejected (fails the card-number check).
