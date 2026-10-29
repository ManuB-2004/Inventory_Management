CREATE DATABASE IF NOT EXISTS ecommerce;

USE ecommerce;

CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100),
    email VARCHAR(100) UNIQUE,
    password VARCHAR(255),
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    contact_number VARCHAR(20) DEFAULT ''
);

CREATE TABLE IF NOT EXISTS products (
    id INT PRIMARY KEY,
    name VARCHAR(255),
    price DECIMAL(10, 2),
    image VARCHAR(255),
    category VARCHAR(100),
    stock INT NOT NULL DEFAULT 15
);

CREATE TABLE IF NOT EXISTS orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_email VARCHAR(100),
    product_id INT,
    quantity INT,
    total_price DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    order_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS shipping (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_name VARCHAR(100),
    shipping_address VARCHAR(255),
    product_id INT
);

-- Insert sample products with realistic stock levels and local images
INSERT INTO products (id, name, price, image, category, stock) VALUES
(1, 'Wireless Bluetooth Headphones', 99.99, 'https://m.media-amazon.com/images/I/61K4azdo8BL._AC_SL1500_.jpg', 'Electronics', 18),
(2, 'Stylish Backpack', 49.99, 'https://i.pinimg.com/originals/67/48/fe/6748feb7d802f3f95db5574680f3ad58.jpg', 'Apparel', 25),
(3, 'Ergonomic Office Chair', 199.99, 'https://i.pinimg.com/736x/45/39/b2/4539b27f2a8c9b31f1de24acd515171e.jpg', 'Home & Garden', 7),
(4, 'Digital Drawing Tablet', 149.99, 'https://c1.neweggimages.com/ProductImage/23-100-244-S07.jpg', 'Electronics', 12),
(5, 'Men''s Classic T-Shirt', 19.99, 'http://localhost:8080/images/05.png', 'Apparel', 30),
(6, 'Gardening Tool Set', 34.50, 'http://localhost:8080/images/06.png', 'Home & Garden', 4),
(7, 'Science Fiction Novel', 12.99, 'http://localhost:8080/images/07.png', 'Books', 15),
(8, 'Smart Watch', 120.00, 'http://localhost:8080/images/08.png', 'Electronics', 3),
(9, 'Women''s Yoga Pants', 29.99, 'http://localhost:8080/images/09.png', 'Apparel', 22),
(10, 'Coffee Maker', 85.00, 'http://localhost:8080/images/10.png', 'Home & Garden', 9),
(11, 'Cookbook: Italian Cuisine', 25.00, 'http://localhost:8080/images/11.png', 'Books', 14),
(12, '4K LED Monitor', 299.99, 'http://localhost:8080/images/12.png', 'Electronics', 2),
(13, 'Winter Jacket', 75.50, 'http://localhost:8080/images/13.png', 'Apparel', 11),
(14, 'Decorative Wall Clock', 39.99, 'http://localhost:8080/images/14.png', 'Home & Garden', 0),
(15, 'Mystery Thriller Novel', 15.99, 'http://localhost:8080/images/15.png', 'Books', 16),
(16, 'Portable Power Bank', 22.00, 'http://localhost:8080/images/16.png', 'Electronics', 20),
(17, 'Casual Sneakers', 55.00, 'http://localhost:8080/images/17.png', 'Apparel', 5),
(18, 'Hand Mixer', 45.00, 'http://localhost:8080/images/18.png', 'Home & Garden', 8),
(19, 'History of Ancient Rome', 18.75, 'http://localhost:8080/images/19.png', 'Books', 10),
(20, 'Wireless Mouse', 29.99, 'http://localhost:8080/images/20.png', 'Electronics', 15)
ON DUPLICATE KEY UPDATE 
    price=VALUES(price), 
    image=VALUES(image), 
    category=VALUES(category), 
    stock=VALUES(stock);

INSERT INTO users (name, email, password, role)
VALUES ('Store Administrator', 'admin@inventory.com', 'Admin@123', 'ADMIN')
ON DUPLICATE KEY UPDATE role='ADMIN';
