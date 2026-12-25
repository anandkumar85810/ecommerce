# Electronics E-Commerce Project Documentation

## 1. Project Overview

Yeh project electronics items ko online bechne ke liye ek REST API-based e-commerce backend hai. Isme category, product, user aur JWT authentication modules implement kiye ja chuke hain.

Example electronics products:

- Mobile phones
- Laptops
- Televisions
- Headphones
- Smartwatches
- Computer accessories
- Home appliances

## 2. Technology Stack

| Component | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| Build Tool | Maven |
| Database | MySQL |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Authentication | JWT |
| Password Encoding | BCrypt |
| Cache | Redis |
| Validation | Jakarta Bean Validation |
| API Style | REST |

## 3. System Architecture

```text
Client
  |
  | HTTP Request
  v
REST Controller
  |
  v
Service / Business Logic
  |
  v
Spring Data JPA Repository
  |
  v
MySQL Database

Authentication Request
  |
  v
JWT Authentication Filter -> JWT Service -> Custom User Details Service

Category Requests
  |
  v
Redis Cache -> Service -> MySQL
```

The project follows a layered architecture:

1. `controller` receives and validates HTTP requests.
2. `service` implements business logic.
3. `repository` performs database operations.
4. `entity` represents JPA database tables.
5. `dto` handles input and output data.
6. `config` configures security and caching.
7. `exception` provides centralized error responses.

## 4. Work Completed Till Now

### 4.1 Application Setup

- Spring Boot application created.
- Java 21 configured.
- Maven wrapper added.
- Spring Web, JPA, Security, Validation, Redis, Spring Cache, and MySQL dependencies configured.
- Hibernate schema update enabled.
- Server configured on port `8080`.

### 4.2 Database Entities

#### User

Fields:

- ID
- Full name
- Email
- Password
- Phone
- Active status
- Role
- Created date
- Updated date

Roles supported:

- `CUSTOMER`
- `ADMIN`

#### Category

Fields:

- ID
- Category name
- Description
- Image URL
- Active status
- Created date
- Updated date

#### Product

Fields:

- ID
- Product name
- Description
- Price
- Stock quantity
- SKU
- Image URL
- Active status
- Category
- Created date
- Updated date

### 4.3 Authentication

The following authentication flow is implemented:

1. User registers through `/api/auth/register`.
2. Password is encoded using BCrypt.
3. The user's role is assigned as `CUSTOMER`.
4. Login validates email and password.
5. JWT is generated on successful registration or login.
6. JWT is required for protected API endpoints.
7. The JWT filter loads the user and sets the Spring Security context.

JWT configuration:

- Token expiration: 15 minutes
- Header format: `Authorization: Bearer <token>`
- Stateless session management
- CSRF disabled for stateless REST APIs

### 4.4 Implemented CRUD APIs

| Module | Endpoint | Operations |
|---|---|---|
| Authentication | `/api/auth/register` | Register |
| Authentication | `/api/auth/login` | Login |
| Users | `/api/users` | Create, read, update, delete |
| Categories | `/api/categories` | Create, read, update, delete |
| Products | `/api/products` | Create, read, update, delete |

#### Product API

- `POST /api/products`
- `GET /api/products`
- `GET /api/products/{id}`
- `PUT /api/products/{id}`
- `DELETE /api/products/{id}`

#### Category API

- `POST /api/categories`
- `GET /api/categories`
- `GET /api/categories/{id}`
- `PUT /api/categories/{id}`
- `DELETE /api/categories/{id}`

#### User API

- `POST /api/users`
- `GET /api/users`
- `GET /api/users/{id}`
- `PUT /api/users/{id}`
- `DELETE /api/users/{id}`

### 4.5 Validation

The project validates:

- Required product name, price, stock quantity, SKU, and category
- Non-negative stock quantity
- Positive product price
- Valid category names
- Valid user email
- Password length
- Maximum field lengths

Validation errors are returned in a structured JSON response.

### 4.6 Redis Caching

Redis caching is enabled for category data:

- Category by ID cache
- All categories cache
- Cache entries expire after 10 minutes

Category create operations clear category caches.

### 4.7 Exception Handling

Central exception handling is configured for:

- Validation failures
- Resource-not-found errors

## 5. Environment Setup

### Prerequisites

- JDK 21
- Maven
- MySQL
- Redis
- IDE such as IntelliJ IDEA or VS Code

### Required Environment Variables

```text
DB_USERNAME=<mysql-username>
DB_PASSWORD=<mysql-password>
JWT_SECRET=<base64-encoded-secret-with-at-least-32-bytes>
```

### Required Services

MySQL database:

```text
Database: ecommerce_db
Host: localhost
Port: 3306
```

Redis:

```text
Host: localhost
Port: 6379
```

### Run the Application

Windows:

```bat
mvnw.cmd spring-boot:run
```

Maven:

```bat
mvn spring-boot:run
```

Base URL:

```text
http://localhost:8080
```

## 6. Current Security Behavior

- `/api/auth/**` is public.
- All other endpoints require JWT authentication.
- Passwords are stored as BCrypt hashes.
- CSRF and HTTP Basic authentication are disabled.
- Spring Security uses stateless sessions.
- User account status is checked for login availability.

## 7. Known Current Limitations

The current project is a backend foundation and not yet a complete e-commerce system.

### 7.1 Missing Business Modules

- Shopping cart
- Address management
- Order management
- Order item management
- Payment processing
- Invoice generation
- Shipping tracking
- Wishlist
- Product reviews and ratings
- Coupon and discount system
- Return and refund management
- Seller/vendor module
- Inventory reservation

### 7.2 Missing Electronics-Specific Features

- Brand management
- Product variants such as RAM, storage, color, and screen size
- Product specifications
- Warranty information
- Replacement or repair policy
- Serial number and IMEI tracking
- Device compatibility
- Product comparison
- Product search with filters
- Featured and recently viewed products
- Stock availability alerts

### 7.3 Security and Authorization

- Customer and admin roles exist, but endpoint authorization is not fully enforced.
- Anyone authenticated can currently access user CRUD endpoints.
- Admin-only operations are not restricted.
- Refresh tokens are not implemented.
- Token revocation and logout are not implemented.
- No access/refresh token separation.
- No account verification or forgot-password flow.

### 7.4 API and Code Quality

- Not all exceptions are mapped to correct HTTP statuses.
- `ResourceNotFoundException` currently returns HTTP 400 instead of 404.
- User update does not validate or update the password.
- Category update and delete do not clear Redis cache entries.
- Products do not have Redis caching yet.
- No pagination or sorting.
- No API versioning.
- No Swagger/OpenAPI documentation.
- No global CORS configuration.
- Redis startup test is for development and should be removed or converted to an integration check.

### 7.5 Testing

- Only the application context load test exists.
- Unit tests are missing for services.
- Controller tests are missing.
- Security tests are missing.
- Repository/integration tests are missing.

## 8. Recommended Development Roadmap

## Phase 1: Stabilize and Secure the Existing System

### Priority: High

1. Fix exception status codes:
   - Return `404 Not Found` for resources that do not exist.
   - Return `400 Bad Request` for duplicate values.
   - Add `401 Unauthorized` and `403 Forbidden` handling.

2. Restrict endpoints using roles:
   - `CUSTOMER`: view products and categories, manage own profile/cart/orders.
   - `ADMIN`: manage users, categories, products, stock, orders, and coupons.

3. Add a dedicated `Address` module.

4. Improve the user module:
   - Prevent duplicate email registration.
   - Validate updates.
   - Prevent password exposure.
   - Separate registration DTO from update DTO.

5. Improve category and product caching:
   - Evict caches on update and delete.
   - Cache product details and product lists.

6. Add pagination and sorting:

   ```text
   GET /api/products?page=0&size=20&sort=price,asc
   ```

7. Remove the Redis startup test or move it to a health check.

## Phase 2: Complete the Ecommerce Catalog

### Priority: High

1. Add `Brand` entity.
2. Add electronics specifications.
3. Add product variants:
   - Color
   - Memory
   - Storage
   - Screen size
   - Processor
4. Add multiple product images.
5. Add warranty and replacement information.
6. Add search:
   - Product name
   - Brand
   - Category
   - SKU
7. Add filters:
   - Minimum and maximum price
   - Brand
   - Category
   - Stock status
   - Rating
   - Featured products
8. Add product comparison.
9. Add recently viewed products.
10. Add inventory/stock alerts.

## Phase 3: Shopping Cart and Checkout

### Priority: High

Create the following entities:

- Cart
- CartItem
- Address
- Order
- OrderItem
- Payment

Recommended order flow:

```text
Browse Product
  -> Add to Cart
  -> Update Quantity
  -> Apply Coupon
  -> Enter Address
  -> Select Payment
  -> Create Order
  -> Decrease Stock
  -> Generate Invoice
  -> Send Confirmation
```

Required APIs include:

- Cart create and update
- Add/remove cart items
- Select delivery address
- Calculate totals and taxes
- Apply discounts
- Place order
- View order history
- Cancel order

## Phase 4: Payments and Fulfillment

### Priority: Medium

Add:

- Payment gateway integration
- Cash on delivery
- UPI/card/wallet support
- Payment verification
- Payment failure handling
- Refund support
- Invoice generation
- Shipment tracking
- Shipping provider integration
- Order status notifications

Recommended order statuses:

```text
PENDING
CONFIRMED
PACKED
SHIPPED
OUT_FOR_DELIVERY
DELIVERED
CANCELLED
RETURN_REQUESTED
RETURNED
REFUNDED
```

## Phase 5: Customer Features

### Priority: Medium

Add:

- Wishlist
- Product reviews
- Ratings
- Review moderation
- Recently viewed products
- Frequently bought together
- Product recommendations
- Coupon and promotion management
- Account verification
- Forgot and reset password
- Email notifications
- Notification preferences

## Phase 6: Admin and Seller Management

### Priority: Medium

Create an admin panel API for:

- Dashboard statistics
- Total users
- Total orders
- Revenue
- Product stock
- Low-stock alerts
- Top-selling products
- Category performance
- User and order management
- Coupon management
- Order status updates
- Cancellation/refund approval
- Sales reports

Optional seller support:

- Seller registration
- Seller verification
- Seller product management
- Seller payout
- Seller order dashboard

## Phase 7: Production Readiness

### Priority: High

1. Use database migration tools such as Flyway or Liquibase.
2. Replace `ddl-auto=update` with controlled migrations.
3. Add Docker and Docker Compose.
4. Add Swagger/OpenAPI.
5. Add structured logging.
6. Add health endpoints and metrics.
7. Add centralized configuration for profiles.
8. Use `.env` or a secret manager.
9. Add CORS and request size limits.
10. Add rate limiting.
11. Add transaction and concurrency protection for stock.
12. Add integration tests and CI/CD.

## 9. Suggested Database Extensions

```text
users
categories
brands
products
product_images
product_specifications
product_variants
carts
cart_items
addresses
orders
order_items
payments
shipments
reviews
wishlists
coupons
coupon_usage
notifications
```

Key relationship changes:

- One category has many products.
- One brand has many products.
- One product has many images.
- One product has many specifications.
- One product has many variants.
- One user has many addresses.
- One user has one active cart.
- One cart has many cart items.
- One user has many orders.
- One order has many order items.
- One order has one payment.
- One order has one or more shipments.

## 10. Testing Plan

### Unit Tests

- Authentication service
- Registration duplicate-email check
- Password encoding
- Product service
- Category service
- User service
- JWT token generation and validation

### Integration Tests

- Controller request/response behavior
- Validation errors
- Authentication and authorization
- Database repositories
- Redis caching
- Stock updates
- Order creation

### Security Tests

- Public authentication endpoints
- Protected endpoint access
- Customer/admin authorization
- Disabled account handling
- Invalid or expired JWT handling

## 11. Recommended First Development Tasks

For the next development sprint, the recommended order is:

1. Add role-based endpoint authorization.
2. Correct exception handling and HTTP status codes.
3. Add address management.
4. Add cart and cart-item entities.
5. Add order and order-item entities.
6. Add stock validation during checkout.
7. Add pagination, filtering, and sorting.
8. Add Swagger/OpenAPI documentation.
9. Add unit and integration tests.
10. Add Docker configuration.

## 12. Suggested Folder Structure for Future Modules

```text
src/main/java/com/ecommerce/
  auth/
  config/
  exception/
  user/
  address/
  category/
  brand/
  product/
  cart/
  order/
  payment/
  shipment/
  review/
  wishlist/
  coupon/
  notification/
```

## 13. Final Summary

The project currently provides a usable backend foundation for electronics e-commerce: user authentication, categories, products, users, MySQL persistence, Redis caching, validation, and JWT security are implemented.

The next major milestone should be to complete secure role management and shopping domain modules, especially:

1. Role-based authorization
2. Cart
3. Address
4. Checkout
5. Orders
6. Payments
7. Inventory management
8. Reviews and wishlist
9. Admin dashboard APIs
10. Production deployment support
