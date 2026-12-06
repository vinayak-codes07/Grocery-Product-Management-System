# 🛒 Grocery Product Management System

![Java](https://img.shields.io/badge/Java-17-orange?logo=openjdk)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.5-6DB33F?logo=springboot&logoColor=white)
![Spring Data JPA](https://img.shields.io/badge/Spring%20Data-JPA-6DB33F)
![Bootstrap](https://img.shields.io/badge/Bootstrap-5.3-7952B3?logo=bootstrap&logoColor=white)
![Build](https://img.shields.io/badge/build-Maven-C71A36?logo=apachemaven&logoColor=white)
[![Live Demo](https://img.shields.io/badge/Live%20Demo-Railway-0B0D0E?logo=railway&logoColor=white)](https://grocery-product-management-system-production.up.railway.app/)

**🔗 Live demo: https://grocery-product-management-system-production.up.railway.app/**

A full-stack web application for managing grocery inventory. It provides a REST API built with **Spring Boot** and **Spring Data JPA**, and a responsive single-page frontend built with **HTML, Bootstrap 5 and vanilla JavaScript**.

Store staff can add, edit and delete products, spot low-stock items at a glance, and run quick reports by price, category and stock level.

---

## 📑 Table of Contents
- [Features](#-features)
- [Live Demo](#-live-demo)
- [Screenshots](#-screenshots)
- [Tech Stack](#-tech-stack)
- [Project Structure](#-project-structure)
- [Getting Started](#-getting-started)
- [Configuration](#-configuration)
- [Deployment on Railway](#-deployment-on-railway)
- [REST API](#-rest-api)
- [Validation & Business Rules](#-validation--business-rules)
- [Error Handling](#-error-handling)
- [Frontend Overview](#-frontend-overview)
- [Testing](#-testing)
- [Future Enhancements](#-future-enhancements)
- [Author](#-author)

---

## ✨ Features

- **Full CRUD** for grocery products (ID, name, category, price, quantity)
- **Reports**
  - Products at or above a **minimum price**
  - Products by **category** (case-insensitive)
  - **Top-N products by stock**
- **Low-stock warnings**: a badge appears when quantity falls below a configurable threshold (red "Out of stock" at 0)
- **Sorting** of the product list by ID, name, category, price, quantity, or lowest stock first
- **Layered validation**: browser form, bean validation on the request object, and business rules in the service layer
- **Consistent JSON error responses** with field-level messages
- **Zero-setup database**: in-memory H2 with sample data, and an optional MySQL configuration
- Add/Edit **modal form**, delete confirmation, and dismissible alerts

---

## 🌐 Live Demo

The application is deployed on **Railway** and open to everyone:

| What | Link |
|------|------|
| Web application | [https://grocery-product-management-system-production.up.railway.app/](https://grocery-product-management-system-production.up.railway.app/) |
| All products (JSON) | [https://grocery-product-management-system-production.up.railway.app/api/v1/products](https://grocery-product-management-system-production.up.railway.app/api/v1/products) |
| Top 3 by stock | [https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/top-stock?limit=3](https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/top-stock?limit=3) |
| Dairy products | [https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/category?category=dairy](https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/category?category=dairy) |
| Price 200 or more | [https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/price?minPrice=200](https://grocery-product-management-system-production.up.railway.app/api/v1/products/reports/price?minPrice=200) |

> The first request may be slow if the service was idle and is waking up.

---

## 📸 Screenshots

Each screenshot shows a live feature of the running application, the requirement it covers, and how it is built.

### 1. Product list with stock badges

![Product list with low-stock and out-of-stock badges](/grocery-product-management/src/docs/screenshots/product-list.png)

**What it shows:** The main page with all 14 products sorted by *Lowest stock first*. Kashmiri Apple (quantity 0) has a red **Out of stock** badge on a pink row. Onion (5), Whole Wheat Atta (6), Paneer (8) and Orange Juice (9) have yellow **Low stock** badges on cream rows. The summary line reads **14 items** and **5 low stock**.

**Requirement covered:** Table of products with low-stock warning badges and Edit/Delete buttons, plus report inputs for Min Price, Category and Top Stock (limit).

**How it is built:**
- **Navbar:** Bootstrap `navbar navbar-dark bg-success` in `index.html`, with the **+ Add Product** button.
- **Reports & Filters card:** three Bootstrap input groups (`col-md-4` each). Min Price calls `/reports/price?minPrice=`, Category calls `/reports/category?category=` and Top Stock calls `/reports/top-stock?limit=`.
- **Sort dropdown:** *Lowest stock first* sends `GET /api/v1/products?sort=lowStock`. `ProductService` sorts by quantity ascending.
- **Low-stock flag:** the server sets `lowStock = quantity < app.low-stock-threshold` (default 10) in each `ProductResponse`.
- **Badges and row colours:** `renderTable()` in `app.js` shows a red badge when quantity is 0, a yellow badge when `lowStock` is true, and a green badge otherwise. It adds the row class `row-out-of-stock` or `row-low-stock`, which `css/style.css` colours.
- **Counters:** the grey **14 items** and red **5 low stock** badges are counted from the returned list. The out-of-stock item counts as low stock too, because 0 is below 10.
- **Prices:** formatted as rupees with `Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' })`.

### 2. Add Product modal

![Add Product modal](/grocery-product-management/src/docs/screenshots/add-product-modal.png)

**What it shows:** The **Add Product** dialog opened over the dimmed page, with empty fields for Product Name, Category, Price and Quantity, and **Cancel** and **Save** buttons.

**Requirement covered:** Form/modal with inputs for `productName`, `category`, `price` (> 0.00) and `quantity` (>= 0).

**How it is built:**
- **Modal:** a Bootstrap modal (`#productModal`) in `index.html`, opened with `new bootstrap.Modal(...).show()` when **+ Add Product** is clicked. `resetForm()` clears the fields and the hidden `productId`, so the form works as *Add*.
- **Layout:** Product Name and Category are full-width inputs. Price and Quantity sit side by side using `row` and `col-6`. Category is a plain text box that you type in yourself (browser autocomplete is turned off with `autocomplete="off"`).
- **Client-side rules:** `price` has `min="0.01" step="0.01"` and `quantity` has `min="0" step="1"`, both `required`. `app.js` re-checks them with `setCustomValidity` and Bootstrap's `was-validated` styling.
- **Save:** the form submit builds a JSON payload and sends `POST /api/v1/products`. `ProductController.create` checks it with `@Valid`, `ProductService.createProduct` applies the price and quantity rules, and the response is `201 Created` with a `Location` header. The modal then closes, a success alert appears and the table reloads.

### 3. Sorting by quantity (high to low)

![Product list sorted by quantity from high to low](/grocery-product-management/src/docs/screenshots/reports.png)

**What it shows:** The list sorted by *Quantity (high → low)*: Full Cream Milk (120), Tomato (75), Sunflower Oil (64), Toor Dal (55), Tea Powder (47), Basmati Rice (40), Banana (30) and Salted Butter (22). Every row has a green **In stock** badge because each quantity is 10 or more. The report controls (Min Price, Category and Top Stock with limit 3) are visible above the table.

**Requirement covered:** Viewing items by stock level and the report controls panel with `?minPrice=`, `?category=` and `?limit=` inputs.

**How it is built:**
- **Sorting:** the dropdown sends `GET /api/v1/products?sort=quantity`, and `ProductService.comparatorFor` orders by quantity descending, then by ID.
- **Top Stock report:** the **Show** button uses a separate endpoint, `/api/v1/products/reports/top-stock?limit=3`. It calls `findTopNByOrderByQuantityDesc(PageRequest.of(0, limit))` in `ProductRepository`, so the page size becomes the "top N" limit. The summary then reads *Showing: Top 3 by stock*.
- **Query strings:** every report URL is built with `URLSearchParams`, which encodes the values safely.
- **Reset:** **Show All / Reset** returns the page to the full list.

### 4. Edit Product modal

![Edit Product modal with existing values filled in](/grocery-product-management/src/docs/screenshots/Edit%20Product%20modal.png)

**What it shows:** The **Edit Product #10** dialog for Kashmiri Apple 1kg (category Fruits, price 220, quantity 0), filled with the product's current values.

**Requirement covered:** Edit button on each row, with the same form rules as Add (price > 0.00, quantity >= 0).

**How it is built:**
- **Loading the product:** the row's **Edit** button carries `data-action="edit"` and `data-id="10"`. One click listener on the table body reads them and calls `GET /api/v1/products/10`.
- **Filling the form:** `app.js` puts the response into the same modal used for Add, sets the title to `Edit Product #10`, and stores the id in the hidden `productId` field.
- **Saving:** because `productId` is set, **Save** sends `PUT /api/v1/products/10`. `ProductController.update` validates the body with `@Valid`, and `ProductService.updateProduct` re-checks price and quantity before saving. The response is `200 OK`.
- **After saving:** the table reloads. If the quantity is raised from 0 to 10 or more, the red **Out of stock** badge becomes a green **In stock** badge.

---

## 🧰 Tech Stack

| Layer     | Technology |
|-----------|------------|
| Backend   | Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA, Hibernate, Bean Validation |
| Database  | H2 (default, in-memory) / MySQL (optional) |
| Frontend  | HTML5, Bootstrap 5.3 (CDN), JavaScript (Fetch API) |
| Build     | Maven |
| Testing   | JUnit 5, Mockito, Spring Boot Test, MockMvc |

---

## 📁 Project Structure

```
grocery-product-management
├── pom.xml
├── README.md
└── src
    ├── main
    │   ├── java/com/grocery/productmanagement
    │   │   ├── GroceryProductManagementApplication.java
    │   │   ├── controller/ProductController.java
    │   │   ├── service/ProductService.java
    │   │   ├── repository/ProductRepository.java
    │   │   ├── model/Product.java
    │   │   ├── dto/ProductRequest.java
    │   │   ├── dto/ProductResponse.java
    │   │   └── exception/
    │   │       ├── ApiError.java
    │   │       ├── GlobalExceptionHandler.java
    │   │       ├── InvalidProductException.java
    │   │       └── ResourceNotFoundException.java
    │   └── resources
    │       ├── application.properties
    │       ├── data.sql
    │       └── static
    │           ├── index.html
    │           ├── css/style.css
    │           └── js/app.js
    └── test/java/com/grocery/productmanagement
        ├── controller/ProductControllerIntegrationTest.java
        └── service/ProductServiceTest.java
```

---

## 🚀 Getting Started

### Prerequisites
- JDK 17 or newer
- Maven 3.8+ (or the Maven support bundled with Spring Tool Suite / Eclipse / IntelliJ)

### Run with Spring Tool Suite (Eclipse)
1. **File → Import → Maven → Existing Maven Projects** and select the project folder.
2. Wait for the Maven dependencies to download.
3. Right-click `GroceryProductManagementApplication.java` → **Run As → Spring Boot App**.
4. Open **http://localhost:8080** in your browser.

### Run from the command line
```bash
git clone https://github.com/vinayak-codes07/Grocery-Product-Management-System.git
cd Grocery-Product-Management-System/grocery-product-management
mvn spring-boot:run
```

### Build a runnable JAR
```bash
mvn clean package
java -jar target/product-management-1.0.0.jar
```

The app starts on **http://localhost:8080** with 14 sample products already loaded.

---

## ⚙️ Configuration

All settings live in `src/main/resources/application.properties`.

| Property | Default | Description |
|----------|---------|-------------|
| `server.port` | `8080` | HTTP port |
| `app.low-stock-threshold` | `10` | A product is "low stock" when `quantity < threshold` |
| `spring.datasource.url` | `jdbc:h2:mem:grocerydb` | Database connection |

### H2 console (default database)
Available at **http://localhost:8080/h2-console**

| Field | Value |
|-------|-------|
| JDBC URL | `jdbc:h2:mem:grocerydb` |
| User | `sa` |
| Password | *(empty)* |

H2 is in-memory, so data resets on every restart.

### Switching to MySQL
1. Create the database: `CREATE DATABASE grocerydb;`
2. In `application.properties`, comment out the H2 block and uncomment the MySQL block, then set your username and password.
3. After the first run, set `spring.sql.init.mode=never` so the sample data in `data.sql` is not inserted again on each start.

---

## 🔌 REST API

Base URL: `/api/v1/products`

### CRUD

| Method | Endpoint | Description | Success |
|--------|----------|-------------|---------|
| GET | `/api/v1/products` | List all products. Optional `?sort=id\|name\|category\|price\|quantity\|lowStock` | 200 |
| GET | `/api/v1/products/{id}` | Get a product by ID | 200 |
| POST | `/api/v1/products` | Create a product | 201 + `Location` header |
| PUT | `/api/v1/products/{id}` | Update a product | 200 |
| DELETE | `/api/v1/products/{id}` | Delete a product | 204 |

### Reports

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/v1/products/reports/price?minPrice=100` | Products with price ≥ `minPrice` (cheapest first) |
| GET | `/api/v1/products/reports/category?category=dairy` | Products in a category, case-insensitive (lowest stock first) |
| GET | `/api/v1/products/reports/top-stock?limit=5` | Top N products by quantity. `limit` defaults to 5, allowed range 1–100 |

### Request body (POST / PUT)

```json
{
  "productName": "Paneer 200g",
  "category": "Dairy",
  "price": 95.00,
  "quantity": 8
}
```

### Response body

```json
{
  "productId": 5,
  "productName": "Paneer 200g",
  "category": "Dairy",
  "price": 95.00,
  "quantity": 8,
  "lowStock": true
}
```

### Example requests (curl)

```bash
# List products, lowest stock first
curl "http://localhost:8080/api/v1/products?sort=lowStock"

# Create a product
curl -X POST http://localhost:8080/api/v1/products \
  -H "Content-Type: application/json" \
  -d '{"productName":"Brown Bread","category":"Bakery","price":45.00,"quantity":25}'

# Update a product
curl -X PUT http://localhost:8080/api/v1/products/1 \
  -H "Content-Type: application/json" \
  -d '{"productName":"Basmati Rice 5kg","category":"Grains","price":679.00,"quantity":35}'

# Delete a product
curl -X DELETE http://localhost:8080/api/v1/products/1

# Reports
curl "http://localhost:8080/api/v1/products/reports/price?minPrice=200"
curl "http://localhost:8080/api/v1/products/reports/category?category=dairy"
curl "http://localhost:8080/api/v1/products/reports/top-stock?limit=3"
```

---

## ✅ Validation & Business Rules

| Field | Rule |
|-------|------|
| `productName` | Required, up to 120 characters |
| `category` | Required, up to 60 characters |
| `price` | **Greater than 0.00**, at most 2 decimal places |
| `quantity` | **0 or more**, whole number |

Validation is applied in three places:
1. **Browser**: Bootstrap form validation in `app.js`
2. **Controller**: `@Valid` on `ProductRequest` (Jakarta Bean Validation)
3. **Service**: `ProductService.validate(...)` protects the business rules for any caller

Low-stock check: `quantity < app.low-stock-threshold`.

---

## 🚨 Error Handling

Errors are returned as JSON by `GlobalExceptionHandler`.

| Status | When |
|--------|------|
| 400 | Validation failure, missing or invalid parameter, malformed JSON |
| 404 | Product not found |
| 500 | Unexpected server error |

Example (400):

```json
{
  "timestamp": "2026-11-29T10:50:12.345",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "price": "Price must be greater than 0.00",
    "quantity": "Quantity must be 0 or more"
  }
}
```

---

## 🖥️ Frontend Overview

The UI is served from `src/main/resources/static` at the root URL.

- **Navbar** with an **Add Product** button that opens the modal form
- **Reports & Filters** panel with inputs and buttons for Min Price, Category (typed manually) and Top Stock limit, plus a sort dropdown and a reset button
- **Product table** with Edit and Delete buttons per row
  - 🟡 **Low stock** badge when quantity is below the threshold
  - 🔴 **Out of stock** badge when quantity is 0
- **Add/Edit modal** with client-side validation (price > 0.00, quantity ≥ 0)
- **Delete confirmation** modal
- All product text is HTML-escaped before rendering

> Bootstrap is loaded from the jsDelivr CDN, so the browser needs internet access.

---

## 🚂 Deployment on Railway

Live URL: **https://grocery-product-management-system-production.up.railway.app/**

### Deploy your own copy
1. Push the project to GitHub.
2. On [railway.com](https://railway.com) choose **New Project → Deploy from GitHub repo** and select this repository.
3. Because the Maven project sits in the `grocery-product-management` folder, set the service **Root Directory** to `grocery-product-management` (Settings → Source).
4. Railway builds the Maven project and starts the Spring Boot application.
5. Under **Settings → Networking**, click **Generate Domain** to get a public URL.

### Port
Railway provides the port in the `PORT` environment variable. Use this line in `application.properties` so the app listens on it (it falls back to 8080 on your own computer):

```properties
server.port=${PORT:8080}
```

### Database on Railway
- With the default H2 database, data is stored in memory, so it **resets every time the service restarts or redeploys**.
- For data that persists, add a **MySQL** database to the Railway project and set these variables on the application service. Spring Boot reads them in place of the values in `application.properties`:

```
SPRING_DATASOURCE_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}
SPRING_DATASOURCE_USERNAME=${{MySQL.MYSQLUSER}}
SPRING_DATASOURCE_PASSWORD=${{MySQL.MYSQLPASSWORD}}
SPRING_DATASOURCE_DRIVER_CLASS_NAME=com.mysql.cj.jdbc.Driver
SPRING_JPA_HIBERNATE_DDL_AUTO=update
```

- After the first successful start, also set `SPRING_SQL_INIT_MODE=never` so the sample data in `data.sql` is not inserted again on every restart.
- Never commit real passwords to GitHub. Keep them in Railway variables.

---

## 🧪 Testing

```bash
mvn test
```

- `ProductServiceTest`: unit tests (Mockito) for the validation rules and low-stock logic
- `ProductControllerIntegrationTest`: MockMvc tests covering the CRUD lifecycle, validation errors, and all three reports

---

## 🔮 Future Enhancements

- Pagination and server-side search
- Authentication and role-based access (admin / staff)
- Supplier and expiry-date tracking
- CSV import/export
- Swagger / OpenAPI documentation
- Docker and Docker Compose setup

---

## 👤 Author

**vinayak-codes07**
GitHub: [@vinayak-codes07](https://github.com/vinayak-codes07)

---

## 📄 License

This project is for educational purposes. Add a license of your choice (for example MIT) before publishing.
