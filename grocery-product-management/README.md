# Grocery Product Management System

Spring Boot 3 + Spring Data JPA backend with a Bootstrap 5 / vanilla JS frontend.

## Requirements
- JDK 17 or newer
- Spring Tool Suite (Eclipse) with the built-in Maven (m2e) support, or Maven 3.8+

## Run in Spring Tools (Eclipse)
1. **File → Import → Maven → Existing Maven Projects** → select this folder → Finish
   (wait for dependencies to download).
2. Right-click `GroceryProductManagementApplication` → **Run As → Spring Boot App**
   (or **Run As → Java Application**).
3. Open **http://localhost:8080** for the UI.

## Run from the command line
```
mvn spring-boot:run
mvn test            # unit + integration tests
```

## Project structure
```
src/main/java/com/grocery/productmanagement
├── GroceryProductManagementApplication.java
├── controller/ProductController.java      CRUD + /reports/{price|category|top-stock}
├── service/ProductService.java            validation, low-stock flag, sorting
├── repository/ProductRepository.java      JPA queries
├── model/Product.java                     ProductID, ProductName, Category, Price, Quantity
├── dto/ProductRequest.java, ProductResponse.java
└── exception/                             JSON error handling (400 / 404 / 500)
src/main/resources
├── application.properties                 H2 default, MySQL block ready to enable
├── data.sql                               14 sample grocery products
└── static/ (index.html, css/style.css, js/app.js)   the frontend
```

## REST API (`/api/v1/products`)
| Method | URL | Description |
|--------|-----|-------------|
| GET | `/api/v1/products?sort=id\|name\|category\|price\|quantity\|lowStock` | List all products |
| GET | `/api/v1/products/{id}` | Get one product |
| POST | `/api/v1/products` | Create (201 + Location) |
| PUT | `/api/v1/products/{id}` | Update |
| DELETE | `/api/v1/products/{id}` | Delete (204) |
| GET | `/api/v1/products/reports/price?minPrice=100` | Price >= minPrice (cheapest first) |
| GET | `/api/v1/products/reports/category?category=dairy` | Category, case-insensitive (lowest stock first) |
| GET | `/api/v1/products/reports/top-stock?limit=5` | Top N by quantity (default 5, max 100) |

Sample body:
```json
{ "productName": "Paneer 200g", "category": "Dairy", "price": 95.00, "quantity": 8 }
```

### Validation rules
- `price` must be **> 0.00** (max 2 decimals), `quantity` must be **>= 0**,
  `productName` and `category` are required.
- Enforced three times: browser form, bean validation on `ProductRequest`, and
  `ProductService.validate(...)`.
- Errors return JSON, e.g. `{"status":400,"message":"Validation failed","fieldErrors":{"price":"Price must be greater than 0.00"}}`.

### Low-stock logic
A product is **low stock** when `quantity < app.low-stock-threshold`
(default `10`, set in `application.properties`). The API returns a `lowStock`
boolean; the UI shows a yellow "Low stock" badge (red "Out of stock" at 0).

## Database
- **Default:** in-memory H2 (resets on restart). Console: http://localhost:8080/h2-console,
  JDBC URL `jdbc:h2:mem:grocerydb`, user `sa`, empty password.
- **MySQL:** create schema `grocerydb`, then follow the commented block in
  `application.properties`. Set `spring.sql.init.mode=never` after the first run
  so the sample data isn't inserted again.

## Notes
- `findTopNByOrderByQuantityDesc(Pageable)` uses an explicit `@Query`. A derived
  query named `findTop...By` is read by Spring Data as "Top 1", which would ignore
  the page size and return a single row.
- The UI loads Bootstrap from the jsDelivr CDN, so the browser needs internet access.
- Prices are formatted as INR (₹) in `static/js/app.js`; change the `Intl.NumberFormat`
  line to use another currency.
