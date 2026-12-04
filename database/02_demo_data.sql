-- OPTIONAL: disposable classroom demo only. Never use these public passwords in production.
-- All three demo accounts use DemoOnly!2026.
BEGIN;
INSERT INTO users(username,password_hash,full_name,email,role,department,shipping_address) VALUES ('admin', 'pbkdf2_sha256$600000$XiKq0KtOp/NNBkrNjs6eXg==$tvSRvol8ugCxiFwxecuq/TcAufIYtQ2DIuvk96Ucvlw=', 'Demo Administrator', 'admin@example.test', 'ADMIN', 'Sales', NULL);
INSERT INTO users(username,password_hash,full_name,email,role,department,shipping_address) VALUES ('customer1', 'pbkdf2_sha256$600000$tmp0PolJBn3IUstEFJTFXQ==$M4kdsEawZTFv22naMhBLYVTan/fZMKf0G4YmHT97HKU=', 'Demo Customer One', 'customer1@example.test', 'CUSTOMER', NULL, 'Demo address 1');
INSERT INTO users(username,password_hash,full_name,email,role,department,shipping_address) VALUES ('customer2', 'pbkdf2_sha256$600000$/3bKjXeaZ6v4HhsD9AcW0A==$sz2Etip2Hqsy8JRtgVsUgQrvP8p21aSH5jx4ZSu0e2I=', 'Demo Customer Two', 'customer2@example.test', 'CUSTOMER', NULL, 'Demo address 2');
INSERT INTO products(product_name,category,price,stock_quantity) VALUES ('Wireless Mouse Logitech','Electronics',25.50,50),('Mechanical Keyboard Keychron','Electronics',85.00,30),('USB-C Hub 7-in-1','Accessories',35.00,40),('Laptop Stand Aluminum','Accessories',20.00,25);
COMMIT;
