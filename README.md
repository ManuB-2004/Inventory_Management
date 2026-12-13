# Apex Inventory Management System

A full-stack inventory management and e-commerce platform built with Java (backend) and vanilla HTML/CSS/JavaScript (frontend).

## Features

### Customer Features
- **Product Catalog** - Browse 20+ products across 4 categories (Electronics, Apparel, Home & Garden, Books)
- **Search & Filter** - Real-time search with category filtering and sorting (price, stock, name)
- **Shopping Cart** - Persistent cart with quantity management and stock validation
- **Wishlist** - Save products for later with one-click add to cart
- **User Authentication** - Secure registration/login with PBKDF2 password hashing
- **Order Management** - Place orders with shipping address, automatic stock deduction
- **Order History** - View past orders with status tracking (Pending, Processing, Shipped, Delivered, Cancelled)
- **Printable Receipts** - Generate professional invoices for orders
- **Dark/Light Mode** - Full theme support with system preference detection
- **Interactive Maps** - Leaflet-powered shipping address geocoding

### Admin Features
- **Analytics Dashboard** - Revenue, orders, users, low-stock alerts
- **Inventory Management** - CRUD operations for products (add, edit, delete, stock adjustment)
- **Order Management** - View all customer orders, update status
- **User Management** - View registered users, delete non-admin accounts
- **Role-based Access** - Admin-only endpoints with token authentication

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Java 17+, `com.sun.net.httpserver.HttpServer` |
| Database | MySQL 8.0+ with JDBC |
| Password Security | PBKDF2 with HMAC-SHA256 (10,000 iterations) |
| Frontend | Vanilla HTML5, Tailwind CSS, Font Awesome 6 |
| Maps | Leaflet.js + OpenStreetMap Nominatim |
| Build | No build step required (runs directly) |

## Project Structure

```
inventory_management/
├── backend/
│   ├── MainServer.java       # HTTP server with REST endpoints
│   ├── db/
│   │   └── DBConnection.java # MySQL connection utility
│   ├── setup.sql             # Database schema & seed data
│   └── mysql-connector-j-8.0.33.jar
├── frontend/
│   └── index.html            # Complete SPA with all features
├── images/                   # Product images (05.png - 20.png)
├── .gitignore
└── README.md
```

## API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/products` | GET | List all products with stock |
| `/auth` | POST | Register, login, logout |
| `/order` | POST | Place new order |
| `/orders` | GET | Get user's order history |
| `/user/profile` | GET/POST | Get/update user profile |
| `/admin/products` | POST | Add new product (admin) |
| `/admin/products/update` | POST | Update product (admin) |
| `/admin/products/delete` | POST | Delete product (admin) |
| `/admin/products/stock` | POST | Adjust stock (admin) |
| `/admin/orders` | GET | View all orders (admin) |
| `/admin/orders/status` | POST | Update order status (admin) |
| `/admin/users` | GET/POST | Manage users (admin) |
| `/admin/analytics` | GET | Dashboard metrics (admin) |
| `/images/{filename}` | GET | Serve product images |

## Getting Started

### Prerequisites
- Java 17+
- MySQL 8.0+
- Maven/Gradle (optional, for dependency management)

### Database Setup
1. Start MySQL server
2. Run the setup script:
```sql
SOURCE backend/setup.sql;
```
3. Configure the database connection in PowerShell before starting the backend:
```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/ecommerce?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USER = "root"
$env:DB_PASSWORD = "your_local_mysql_password"
$env:ADMIN_PASSWORD = "choose_a_strong_admin_password"
```
The server creates `admin@inventory.com` with the configured `ADMIN_PASSWORD` if that account does not exist. Keep these values out of GitHub.

### Running the Backend
```bash
cd backend
# Compile
javac -cp "mysql-connector-j-8.0.33.jar" db/DBConnection.java MainServer.java

# Run
java -cp ".:mysql-connector-j-8.0.33.jar" MainServer
```
Server starts on `http://localhost:8080`

### Running the Frontend
Open `frontend/index.html` directly in a browser, or serve it:
```bash
cd frontend
npx serve .
# or
python -m http.server 3000
```
Then visit `http://localhost:3000`

## Security Features
- **PBKDF2 Password Hashing** - Industry-standard with salt and iterations
- **SQL Injection Prevention** - All queries use PreparedStatements
- **CORS Configuration** - Configured for development
- **Session Management** - UUID-based tokens with in-memory storage
- **Admin Role Protection** - Endpoint-level authorization checks

## Screenshots
## Screenshots

### Products
![Products](screenshots/products.png)

### Registration
![Registration](screenshots/register.png)

### Shopping Cart
![Shopping Cart](screenshots/cart.png)

### Orders
![Orders](screenshots/orders.png)

### Admin Dashboard
![Admin Dashboard](screenshots/admin%20dashboard.png)

## License
MIT License - Feel free to use for learning or commercial projects.

## Contributing
Pull requests welcome! For major changes, please open an issue first.
