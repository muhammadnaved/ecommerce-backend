-- Seed data for testing and development

-- Insert test users (password is 'password123' encrypted with BCrypt)
-- Default password hash for 'password123' with BCrypt strength 12
INSERT INTO users (username, email, password, role, created_at, updated_at) VALUES
    ('admin', 'admin@ecommerce.com', '$2a$12$JXR.i6oyCC4ZqyY49MhDoe4UzQK4El2z5zH91ehGp2nfuCev105hq', 'ADMIN', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('premium_user', 'premium@ecommerce.com', '$2a$12$JXR.i6oyCC4ZqyY49MhDoe4UzQK4El2z5zH91ehGp2nfuCev105hq', 'PREMIUM_USER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('regular_user', 'user@ecommerce.com', '$2a$12$JXR.i6oyCC4ZqyY49MhDoe4UzQK4El2z5zH91ehGp2nfuCev105hq', 'USER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

-- Insert sample products
INSERT INTO products (name, description, price, quantity, deleted, created_at, updated_at) VALUES
    ('Laptop', 'High-performance laptop with 16GB RAM and 512GB SSD', 1299.99, 50, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Smartphone', 'Latest smartphone with advanced camera system', 899.99, 100, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Headphones', 'Wireless noise-cancelling headphones', 249.99, 200, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Mouse', 'Ergonomic wireless mouse', 29.99, 500, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Keyboard', 'Mechanical gaming keyboard', 149.99, 150, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Monitor', '27-inch 4K monitor', 399.99, 75, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Webcam', 'HD webcam with auto-focus', 79.99, 300, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP),
    ('Tablet', '10-inch tablet with stylus support', 449.99, 120, FALSE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP);

