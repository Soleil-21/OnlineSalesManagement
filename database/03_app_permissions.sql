-- Optional: as DB owner, AFTER creating a LOGIN role named sales_app in pgAdmin
-- and setting a strong password for it. Run in online_sales_fixed.
GRANT CONNECT ON DATABASE online_sales_fixed TO sales_app;
GRANT USAGE ON SCHEMA public TO sales_app;
GRANT SELECT ON users,products,orders,order_items TO sales_app;
GRANT INSERT ON products,orders,order_items TO sales_app;
-- Registration may insert profile fields only. It cannot supply role or department.
REVOKE INSERT ON users FROM sales_app;
GRANT INSERT (username,password_hash,full_name,email,shipping_address) ON users TO sales_app;
GRANT UPDATE (product_name,category,price,stock_quantity,active) ON products TO sales_app;
GRANT UPDATE (status) ON orders TO sales_app;
GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO sales_app;
