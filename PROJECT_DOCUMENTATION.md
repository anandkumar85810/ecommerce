# Electronics E-Commerce Project Documentation and Independent Review

**Review date:** 2026-12-25  
**Review scope:** Complete source tree, entity relationships, repositories, services, controllers, configuration, security, Maven build, packaged JAR startup, MySQL, Redis, and major API flows.

## 1. Overall Assessment

**Overall project quality score: 56/100**

The project is a working prototype-level Spring Boot e-commerce backend. Authentication, catalog CRUD, carts, addresses, order placement, order items, and a mock payment flow are implemented. The customer flow is partially functional, but the project is not production-ready.

**Overall status:** PARTIALLY COMPLETE

**Production-readiness:** NOT READY

The primary blockers are:

- Payment success now confirms the order; real gateway verification remains unavailable.
- Historical orders retain a live address relationship instead of an address snapshot.
- Category entity now uses only `categoryName`; legacy physical `name` data is backfilled and migrated safely.
- Hibernate `ddl-auto=validate` is enabled for database verification.
- Flyway is configured to manage schema migrations.
- Testing coverage is effectively limited to one context-load test.
- No pagination, real payment gateway integration, refresh tokens, logout, or token revocation.

## 2. Technology and Architecture

| Component | Implementation |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 4.1.1 |
| Build Tool | Maven Wrapper |
| Database | MySQL/MariaDB-compatible database |
| Database name | `ecommerce_db` |
| ORM | Spring Data JPA / Hibernate |
| Security | Spring Security |
| Authentication | Stateless JWT |
| Password encoding | BCrypt |
| Cache | Redis / Spring Cache |
| Validation | Jakarta Bean Validation |
| API style | REST / JSON |

The project uses a layered technical-package structure:

```text
auth
config
controller
dto/request
dto/response
entity
exception
repository
service
```

The package structure is understandable and consistently uses controllers, services, repositories, entities, and DTOs. It is not module-oriented, so larger features such as Address, Order, and Payment are split across shared technical packages.

The code is written in concrete service classes. There are no `ServiceImpl` classes or mapper classes.

## 2.1 Flyway Database Migration Strategy

Flyway is enabled for schema management.

Configuration files:

- `pom.xml`: Flyway core, Flyway MySQL, and Spring Boot Flyway starter dependencies.
- `src/main/resources/application.properties`: Hibernate `ddl-auto=validate` and common Flyway settings.
- `src/main/resources/application-local.properties`: local development baseline settings.
- `src/main/resources/application-prod.properties`: production database URL and migration settings.
- `src/main/resources/db/migration/V1__initial_schema.sql`: initial schema baseline for an empty database.

Hibernate no longer generates or updates the schema. It validates the application entities against the migrated database.

Existing-database procedure:

1. Take a `mysqldump` backup.
2. Restore and test on a separate copy.
3. Start the application with `spring.flyway.baseline-on-migrate=true`.
4. Flyway creates `flyway_schema_history` and baselines the existing schema at version 1.
5. V1 is not reapplied to the existing database because the baseline records the existing schema.
6. Future schema changes must be added as new versioned migration files and deployed normally.

Production configuration should set `spring.flyway.baseline-on-migrate=false` after the existing database has been baselined once.

## 3. Module-wise Review

### 3.1 Authentication

**Status:** PARTIALLY COMPLETE

Implemented:

- Public register and login controllers.
- BCrypt password hashing.
- JWT generation with email subject and role claim.
- JWT request filtering.
- Stateless Spring Security sessions.
- Disabled-account enforcement.

Files:

- `src/main/java/com/ecommerce/auth/controller/AuthController.java`
- `src/main/java/com/ecommerce/auth/service/AuthService.java`
- `src/main/java/com/ecommerce/auth/security/JwtService.java`
- `src/main/java/com/ecommerce/auth/security/JwtAuthenticationFilter.java`
- `src/main/java/com/ecommerce/auth/security/CustomUserDetailsService.java`
- `src/main/java/com/ecommerce/config/SecurityConfig.java`

Remaining issues:

- Role-based authorization rules are now implemented; remaining authorization improvements include refresh-token revocation and stricter API ownership testing.
- No refresh-token flow.
- No logout or server-side token revocation.
- No login throttling or account lockout.
- Authentication exceptions do not have fully consistent API responses.
- CSRF is disabled as appropriate for stateless REST APIs, but CORS and rate limiting are absent.

### 3.2 User Management

**Status:** PARTIALLY COMPLETE

Implemented:

- User entity and CRUD service/controller.
- Unique email repository lookup.
- BCrypt password hashing during registration.
- Customer role assignment.

Issues:

- `getUserById()` now includes the user ID.
- Direct `POST /api/users` rejects duplicate email addresses with HTTP 409.
- `PUT /api/users/{id}` uses `UserUpdateRequest` and hashes an optional new password with BCrypt.
- Email changes allow the current user's existing email and reject email addresses owned by another user.
- Role and administrative privileges are not accepted or changed by the user update DTO.
- User CRUD is not restricted to administrators or profile owners.
- No pagination or dedicated update DTO.

### 3.3 Category Management

**Status:** PARTIALLY COMPLETE

Implemented:

- Category entity and CRUD APIs.
- Redis cache for category-by-ID and all-category reads.
- Category timestamps.

Issues:

- Category update and delete evict both category caches.
- The canonical field is `categoryName`.
- Legacy physical `name` data is migrated by `CategoryNameMigration`.
- Duplicate category names are rejected by the service.
- Category create, update, and delete cache entries are evicted.

### 3.4 Product Management

**Status:** PARTIALLY COMPLETE

Implemented:

- Product CRUD.
- Category foreign-key relationship.
- SKU uniqueness checks.
- Price, stock, and SKU validation.
- Pessimistic stock locking for checkout.

Issues:

- Create returns HTTP 200 instead of 201.
- Delete returns HTTP 200 instead of 204.
- No pagination, sorting, search, or filtering.
- Product list loading can produce lazy-loading/N+1 behavior through the category relationship.
- Product write operations are not role protected.
- No database check constraints for negative stock or non-positive price.

### 3.5 Cart and CartItem

**Status:** PARTIALLY COMPLETE

Implemented:

- One cart per authenticated user.
- CartItem unique cart/product constraint.
- Add, increment, update, remove, clear, and summary operations.
- Active-product and available-stock checks.
- CartItem ownership verification.

Issues:

- `CartService` and `CartItemService` duplicate cart lookup, user lookup, ownership, stock validation, and CartItem mapping:
  - `src/main/java/com/ecommerce/service/CartService.java`
  - `src/main/java/com/ecommerce/service/CartItemService.java`
- Both services expose overlapping add/update/remove behavior.
- Concurrent duplicate-cart or duplicate-CartItem creation needs stronger database-level and service-level concurrency handling.
- Cart update endpoint DTO includes `productId`, but the product ID is not used.
- No pagination or sorting is required for normal carts but is useful for large data only.
- The cart price snapshot is stored at `priceAtAddition`; totals use that snapshot, not the current product price.

### 3.6 Address Management

**Status:** BASIC CRUD COMPLETE

Implemented:

- Address entity with user ownership.
- Create, read, update, delete, and default-address operations.
- Address access and modification are filtered by authenticated user.
- Addresses used by orders cannot be deleted.

Verified behavior:

- A second JWT user received HTTP 404 for another user's address.
- Address default modification was also blocked for another user.

Remaining issues:

- Updating an address when it is used by an order is still allowed.
- Historical order snapshots are independent of later address updates or deletion.
- No address verification or geolocation validation.

### 3.7 Order and OrderItem Management

**Status:** PARTIALLY COMPLETE

Implemented:

- Order and OrderItem entities.
- Owned-address validation.
- Cart-to-order conversion.
- Pessimistic native stock locking.
- Stock deduction.
- OrderItems with product-name, image, unit-price, and subtotal snapshots.
- Cart clearing after placement.
- Order history and individual owned-order retrieval.
- Order cancellation with stock restoration.
- OrderItem retrieval scoped to the owned order.

Verified behavior:

- A complete Address → Cart → Order → OrderItem flow created an order and cleared the cart.
- Stock changed from 5 to 3 after ordering quantity 2.
- A failed mock payment plus cancellation restored the stock.
- An address used by an order could not be deleted and returned HTTP 409.

Remaining issues:

- Successful mock payment now updates the order status to `CONFIRMED`.
- Cancellation does not update a successful refund workflow.
- Address information is now snapshotted on the Order entity.
- No delivery status update endpoint for administrators.
- No shipment/tracking entity or status history.
- No invoice, refund, or paid-cancellation workflow.
- Order history is not paginated.
- EntityGraph does not include `orderItems.product`, creating a possible lazy-loading/N+1 risk.

### 3.8 Payment Management

**Status:** MOCK ONLY

Implemented:

- One payment per order.
- PENDING, SUCCESS, FAILED, refund-related, and mock-payment fields.
- Mock success/failure processing.
- Payment lookup by owned order.
- Payment history for the authenticated user.

Verified behavior:

- Mock success produced `SUCCESS` and a `MOCK-<UUID>` transaction reference.
- Mock failure produced `FAILED`.
- Failed-payment cancellation restored stock.

Remaining issues:

- This is not real payment integration.
- Mock success now confirms the order; real gateway verification is still not implemented.
- No real gateway verification or webhook signature handling.
- No idempotency key or gateway transaction ID model.
- No refund implementation.
- No retry or reconciliation flow.

## 4. Entity and Database Relationship Review

### 4.1 Implemented Relationships

- `User` 1-to-1 `Cart`
- `Cart` 1-to-many `CartItem`
- `Product` 1-to-many `CartItem`
- `User` 1-to-many `Address`
- `User` 1-to-many `Order`
- `Address` 1-to-many `Order`
- `Order` 1-to-many `OrderItem`
- `Product` 1-to-many `OrderItem`
- `Order` 1-to-1 `Payment`
- `Category` 1-to-many `Product`

### 4.2 Relationship and constraint findings

- Cart uses unique `user_id`.
- CartItem uses a unique constraint on `(cart_id, product_id)`.
- Payment uses a unique `order_id` foreign key.
- Address, CartItem, Order, OrderItem, and Payment use required foreign keys.
- Identity primary keys are used.
- Enum values are stored as strings.
- Timestamps are maintained with `@PrePersist` and `@PreUpdate`.

Issues:

- Category has one canonical `categoryName` field; legacy database `name` is migrated and removed.
- Order address is not immutable.
- Quantity and stock validity are not enforced as database check constraints.
- Price and subtotal consistency are not enforced by database constraints.
- No explicit foreign-key cascade policy was added for Address or historical order relationships.
- Flyway V1 initial migration is present at `src/main/resources/db/migration/V1__initial_schema.sql`.
- No explicit indexes were found for large order history or address lookup queries.
- `spring.jpa.open-in-view=true` is active by default and was reported by Spring startup.

## 5. Security Review

### 5.1 What is working

- Auth endpoints are public.
- Protected endpoints require authentication.
- Passwords use BCrypt.
- JWT is signed using HMAC with a Base64-decoded secret of at least 32 bytes.
- The JWT filter loads the current user and disables disabled accounts.
- Cart, Address, Order, OrderItem, and Payment services verify authenticated user ownership.
- Live cross-user address testing passed; another user received HTTP 404.
- Live separate-cart testing passed; separate users received separate cart IDs.

### 5.2 Critical security findings

**Role-based endpoint authorization has been implemented**

`src/main/java/com/ecommerce/config/SecurityConfig.java` now separates public authentication routes, customer/admin catalog reads, admin catalog writes, admin-only user management, and customer/admin ownership-based modules.

Verified live test result:

- An unauthenticated catalog request returned HTTP 401.
- A JWT for a user with `ROLE_CUSTOMER` received HTTP 403 for category creation.

**User management is restricted to ADMIN**

`src/main/java/com/ecommerce/controller/UserController.java` is protected by `@PreAuthorize("hasRole('ADMIN')")` and HTTP authorization rules. Live testing returned HTTP 403 for CUSTOMER access.

**Catalog administration is restricted to ADMIN**

Category and Product POST, PUT, PATCH, and DELETE operations require `ROLE_ADMIN`. Customer and unauthenticated access is denied by both HTTP rules and method-level authorization.

### 5.3 Other security findings

- No logout or refresh-token flow.
- No token revocation or account-token invalidation.
- No login brute-force protection.
- No CORS policy.
- No rate limiting.
- No authentication exception mapping for bad credentials, disabled accounts, or JWT failures.
- No public/private catalog policy.
- Security TRACE logging is enabled in `application.properties`.
- JWT role claim is generated, but endpoint authorization does not inspect it.

## 5.4 Role-based authorization implementation

The following authorization fix is now implemented:

- `/api/auth/**` remains public.
- Product and category GET requests require `CUSTOMER` or `ADMIN`.
- Product and category POST, PUT, PATCH, and DELETE requests require `ADMIN`.
- `/api/users/**` requires `ADMIN`.
- `/api/cart/**`, `/api/addresses/**`, `/api/orders/**`, and `/api/payments/**` require `CUSTOMER` or `ADMIN`.
- Method-level `@PreAuthorize` rules mirror HTTP authorization rules.
- JWT claims are validated against database-loaded Spring authorities in `JwtAuthenticationFilter`.
- Unauthenticated requests return HTTP 401 JSON.
- Authenticated requests without permission return HTTP 403 JSON.

Changed security files:

- `src/main/java/com/ecommerce/config/SecurityConfig.java`
- `src/main/java/com/ecommerce/auth/security/JwtAuthenticationFilter.java`
- `src/main/java/com/ecommerce/controller/CategoryController.java`
- `src/main/java/com/ecommerce/controller/ProductController.java`
- `src/main/java/com/ecommerce/controller/UserController.java`
- `src/main/java/com/ecommerce/controller/CartController.java`
- `src/main/java/com/ecommerce/controller/AddressController.java`
- `src/main/java/com/ecommerce/controller/OrderController.java`
- `src/main/java/com/ecommerce/controller/OrderItemController.java`
- `src/main/java/com/ecommerce/controller/PaymentController.java`

## 6. API Review

### 6.1 Authentication

- `POST /api/auth/register`
- `POST /api/auth/login`

### 6.2 Existing module APIs

- `/api/users`
- `/api/categories`
- `/api/products`
- `/api/cart`
- `/api/addresses`
- `/api/orders`
- `/api/payments`

All current endpoints are scoped under the controller mappings and use DTO request/response objects.

### 6.3 API findings

- Authentication and protected endpoints use JWT.
- Address, Order, Payment, and Cart ownership checks exist.
- User CRUD lacks ownership and role separation.
- Product create/delete status codes are inconsistent.
- Resource not found returns HTTP 404.
- Validation failures return HTTP 400.
- Database conflicts and illegal state conflicts return HTTP 409.
- Invalid JSON and enum values return HTTP 400.
- No Swagger/OpenAPI document is configured.
- No pagination or sorting parameters exist.
- No CORS policy exists.
- No API version prefix exists.
- No standard success-envelope is used across every module.
- No 401/403 JSON response is defined in `GlobalExceptionHandler`.

## 7. Code Quality and Architecture Assessment

### Strengths

- Constructor-based dependency injection.
- Concrete service classes without unnecessary interfaces or `ServiceImpl` classes.
- DTO separation is used for request and response boundaries.
- Bean Validation is applied to request DTOs.
- JPA relationships are mostly explicit.
- Cart, Address, Order, and Payment ownership checks are implemented.
- Transactional order placement and stock locking are present.
- Central exception handling exists.
- The Maven and Spring application structure is recognizable and buildable.

### Weaknesses

- Administrative authorization is not implemented.
- Cart and CartItem logic is duplicated.
- Manual entity/DTO mapping is repeated.
- Category entity uses only the canonical `categoryName` field.
- User update logic now validates email uniqueness and hashes optional password updates.
- Category cache create/update/delete invalidation is implemented.
- Category create/update now reject duplicate canonical category names.
- HTTP status codes are inconsistent.
- No pagination or sorting.
- Flyway migration management is implemented.
- No dedicated service/update DTO separation for all modules.
- Redis startup logic writes test data during startup.
- Open-in-view is enabled.

## 8. Database and Performance Review

### Build-time database status

The fresh Maven test context connected to MySQL successfully and reported:

- JDBC URL: `jdbc:mysql://localhost:3306/ecommerce_db`
- MySQL-compatible driver.
- Hikari connection pool started.
- Hibernate detected a 5.5.5-compatible dialect/server.
- Hibernate warning indicated that the detected dialect/server version is no longer fully supported.

### Performance concerns

- No pagination or sorting in list APIs.
- Product list may trigger lazy category loading.
- CartItem product and product category relationships may require additional queries.
- Order history EntityGraph does not include `orderItems.product`.
- Address and Order lazy relationships can trigger additional queries.
- Redis category cache uses JDK serialization.
- Category update/delete cache entries are evicted.
- Native stock lock query can become a serialization point during checkout.
- Open-in-view may mask lazy-loading problems.
- No read/write query optimization or database query metrics.
- No explicit database indexes for large order/address/payment history queries.

## 9. Bugs and Defects Found

### Critical

No unresolved critical role-based authorization or mock payment/order synchronization bug is currently verified.

Mock payment remains a simulation and is not real payment verification.

### High

1. Order stores a live address relationship instead of an immutable address snapshot.
2. Category migration and cache behavior should be monitored on old databases.
3. Flyway baseline and migration verification are complete for local test databases.
4. User update password and email uniqueness behavior is verified.
5. `getUserById()` omits the ID in the response.
6. Cart and CartItem services duplicate implementation.
7. Category update/delete cache evictions are implemented.
8. No database constraints for stock/quantity/price validity.

### Medium

1. Product create/delete response statuses are inconsistent.
2. CartItem update DTO includes an unused product ID.
3. No pagination or sorting.
4. Redis JDK serialization is not portable.
5. Open-in-view is enabled.
6. Redis startup runner writes test data on every startup.
7. No real payment gateway integration.
8. No refund or shipment workflow.

## 10. Testing and Build Results

### 10.1 Maven

Fresh review command:

```text
mvnw.cmd clean test package
```

Actual result:

- 71 Java source files compiled.
- Six test classes were compiled:
  - `EcommerceApplicationTests`
  - `SecurityAuthorizationTests`
  - `PaymentStateSynchronizationTests`
  - `OrderAddressSnapshotTests`
  - `CategoryNameTests`
  - `UserManagementTests`
- `EcommerceApplicationTests` passed.
- Security authorization tests passed.
- Tests run: 26.
- Failures: 0.
- Errors: 0.
- Maven package built successfully.
- Security authorization tests passed.
- Payment synchronization tests passed.
- Category canonical-name tests passed.
- Flyway V1 and baseline behavior verified on empty and copied databases.
- Address snapshot tests passed.
- Remaining coverage: no dedicated unit/repository/end-to-end integration test suite for all business modules.

### 10.2 Packaged JAR startup

The fresh packaged JAR started successfully on a review port.

Verified startup facts:

- Tomcat started.
- JPA entity manager initialized.
- Hikari created a MySQL connection.
- Redis startup test ran successfully.
- 43 REST mappings were registered.
- Spring reported open-in-view as enabled.

### 10.3 Live API verification

Verified against running JARs:

- Unauthenticated `/api/products` returned HTTP 403.
- Unauthenticated `/api/cart` returned HTTP 403.
- A second user received HTTP 404 for another user's address.
- Address default modification by another user returned HTTP 404.
- Separate users received separate cart IDs.
- Address → Cart → Order → OrderItem flow succeeded.
- Order placement cleared the cart.
- Stock decreased from 5 to 3 for a quantity-2 order.
- Successful mock payment returned `SUCCESS`.
- Failed mock payment returned `FAILED`.
- Failed-payment order cancellation restored stock.
- Address snapshot implementation now allows address deletion without damaging historical orders; live verification returned HTTP 204.
- A user with `ROLE_CUSTOMER` received HTTP 403 for category POST, category PUT, category DELETE, product POST, product PUT, product DELETE, and user POST/PUT/DELETE requests.
- The same CUSTOMER received HTTP 200 for cart, address, order, payment, category GET, and product GET requests.
- An unauthenticated product GET returned HTTP 401.
- Successful mock payment verified the payment became `SUCCESS` and the order became `CONFIRMED`.
- Failed mock payment verified the payment became `FAILED` and the order remained `PENDING`.
- Duplicate successful payment returned HTTP 409.
- Payment request by another user for the order returned HTTP 404.
- Payment request for a cancelled order returned HTTP 409.
- Address update did not change the first order; it retained the original snapshot.
- A second order created after address update used the updated address.
- Deleting the address returned HTTP 204, and both historical order snapshots remained unchanged.
- CATEGORY create/read/update/delete APIs were verified through an ADMIN JWT.
- A linked product returned the original category name before category update.
- The same product returned the updated category name after category update.
- A restart preserved the updated category and product category name.
- The legacy physical `name` column was absent after migration; only `category_name` remained.
- `GET /api/users/{id}` returned the expected user ID.
- Duplicate direct `POST /api/users` returned HTTP 409.
- A unique email update returned the new email.
- An email update to another user's address returned HTTP 409.
- Password updates stored a `$2a$` BCrypt hash and never stored the plain-text value.
- CUSTOMER access to `/api/users` returned HTTP 403.

### 10.4 Flyway migration verification

A backup was created before migration testing:

```text
C:\Users\anand\ecommerce_db_pre_flyway_backup.sql
```

Verified databases:

- `ecommerce_flyway_empty_test`
  - Flyway applied V1 successfully.
  - All application tables were created.
  - Hibernate `validate` startup passed.
- `ecommerce_flyway_copy_test`
  - Flyway created `flyway_schema_history`.
  - The existing copy was baselined successfully at version 1.
  - V1 was not reapplied.
  - Hibernate `validate` startup passed.
  - Existing record counts remained unchanged.

Record-count verification:

| Table | Original | Copy |
|---|---:|---:|
| users | 27 | 27 |
| categories | 8 | 8 |
| products | 3 | 3 |
| orders | 10 | 10 |
| payments | 10 | 10 |

The original `ecommerce_db` database also contains a verified baseline-only Flyway history record:

```text
version=1
description=Existing ecommerce database
type=BASELINE
script=Existing ecommerce database
success=true
```

No SQL migration was applied to the original database. Its existing records were preserved.

## 11. Completed Fixes Already Present

The following fixes or implementations were present and reviewed:

- Cart and CartItem module implementation.
- Address CRUD and ownership enforcement.
- Order and OrderItem entities and checkout flow.
- Mock payment service and payment status handling.
- Native MySQL stock locking for order placement.
- Illegal state and data integrity exception handling.
- 404 handling for missing resources.
- Product/category/address/order/payment DTO separation.
- User, Cart, Address, Order, and Payment ownership lookups.
- Unique Cart, CartItem, and Payment constraints.
- Successful application and JAR startup.
- Role-based HTTP and method-level authorization.
- JWT claim validation against database-loaded authorities.
- JSON HTTP 401 and 403 security responses.
- ADMIN/CUSTOMER/unauthenticated authorization tests.
- Mock payment and order status synchronization tests.
- `UserUpdateRequest` separates administrative profile updates from create data and supports optional password changes.
- User create/update password and email uniqueness behavior is verified.
- Native locked payment lookup for duplicate/concurrent request protection.
- Successful mock payments confirm the corresponding order.
- Failed mock payments leave the order in PENDING.
- Cancelled orders reject further payment processing.
- Address snapshot fields are stored on each Order.
- Existing orders are backfilled safely from live Address rows at startup.
- The live Address relationship is optional and can be detached after address deletion.
- Address deletion preserves historical order snapshots and returned HTTP 204 in live testing.
- Category names now use only `categoryName`; legacy physical `name` data is backfilled and removed.
- Category create/update/delete evict Redis cache entries.

## 12. Pending Improvements

1. Add refresh-token and token revocation support.
2. Add real gateway verification or webhook reconciliation.
3. Consider replacing the remaining live Address relationship with a fully non-relational snapshot-only model after compatibility confidence.
4. Add each future schema change as a new versioned Flyway migration.
6. Add database constraints for quantity, stock, and price.
7. Fix user update and duplicate-email behavior.
8. Add logout, refresh tokens, and token revocation.
9. Add real payment gateway verification or clearly retain mock mode.
10. Add refunds and shipment/tracking status history.
11. Add pagination and sorting.
12. Remove or convert the Redis startup test.
13. Disable open-in-view or migrate it to explicit read-only transactions.
14. Add Swagger/OpenAPI and CORS configuration.
15. Add rate limiting and login throttling.
16. Add comprehensive unit, controller, repository, security, and integration tests.

## 13. Files Requiring Attention

| File | Finding |
|---|---|
| `pom.xml` | Flyway core, Flyway MySQL, and Spring Boot Flyway starter dependencies are configured. |
| `src/main/java/com/ecommerce/config/SecurityConfig.java` | Role authorization, 401/403 handling, and public catalog policy are now implemented. Remaining: refresh/revocation support. |
| `src/main/java/com/ecommerce/controller/UserController.java` | User administration is now restricted to ADMIN. |
| `src/main/java/com/ecommerce/controller/CategoryController.java` | Customer category writes are now denied; cache update/delete eviction remains. |
| `src/main/java/com/ecommerce/controller/ProductController.java` | Customer product writes are now denied; HTTP create/delete statuses remain inconsistent. |
| `src/main/java/com/ecommerce/service/PaymentService.java` | Successful mock payment now confirms order and terminal states are protected; real gateway support remains pending. |
| `src/main/java/com/ecommerce/entity/Order.java` | Stores snapshot fields and keeps the live relationship optional for compatibility. |
| `src/main/java/com/ecommerce/config/AddressSnapshotMigration.java` | Backfills existing snapshots and makes `orders.address_id` nullable safely. |
| `src/main/java/com/ecommerce/entity/Category.java` | Canonical `categoryName` field only. |
| `src/main/java/com/ecommerce/config/CategoryNameMigration.java` | Backfills canonical category names and safely removes the legacy physical `name` column. |
| `src/main/java/com/ecommerce/service/CategoryService.java` | Duplicate-name validation and cache eviction on create/update/delete. |
| `src/main/java/com/ecommerce/service/UserService.java` | Duplicate-email, password hashing, and response-ID fixes are implemented. |
| `src/main/java/com/ecommerce/dto/request/UserUpdateRequest.java` | Optional password and role-free administrative profile update DTO. |
| `src/main/java/com/ecommerce/exception/DuplicateResourceException.java` | Duplicate-email conflict response returns HTTP 409. |
| `src/main/java/com/ecommerce/service/CartService.java` | Duplicate CartItem operations. |
| `src/main/java/com/ecommerce/service/CartItemService.java` | Duplicate cart logic and update DTO mismatch. |
| `src/main/java/com/ecommerce/repository/OrderRepository.java` | Missing `orderItems.product` EntityGraph. |
| `src/main/java/com/ecommerce/repository/PaymentRepository.java` | Added native payment-row locking lookup for ownership and duplicate-processing protection. |
| `src/main/java/com/ecommerce/repository/ProductRepository.java` | Native stock lock query is database-specific. |
| `src/main/java/com/ecommerce/config/RedisCacheConfig.java` | JDK Redis serialization. |
| `src/main/java/com/ecommerce/RedisTestRunner.java` | Startup side effect. |
| `src/main/java/com/ecommerce/exception/GlobalExceptionHandler.java` | Missing explicit authentication/access-denied exception responses. |
| `src/main/resources/application.properties` | Hibernate validation and Flyway settings are configured; TRACE security logging and open-in-view remain pending production cleanup. |
| `src/main/resources/application-local.properties` | Local database and baseline configuration. |
| `src/main/resources/application-prod.properties` | Production database and migration settings. |
| `src/main/resources/db/migration/V1__initial_schema.sql` | Initial database baseline for empty databases. |
| `src/test/java/com/ecommerce/EcommerceApplicationTests.java` | Context-load-only test coverage. |
| `src/test/java/com/ecommerce/PaymentStateSynchronizationTests.java` | Five payment/order state synchronization cases pass. |
| `src/test/java/com/ecommerce/OrderAddressSnapshotTests.java` | Verifies that placing an order copies the selected address snapshot. |
| `src/test/java/com/ecommerce/CategoryNameTests.java` | Verifies canonical category create, update, and duplicate-name behavior. |
| `src/test/java/com/ecommerce/UserManagementTests.java` | Verifies user ID, duplicate email, valid email update, password hashing, and missing-user behavior. |

## 14. Final Production-readiness Recommendation

**Status: NOT PRODUCTION-READY**

The project is suitable for demonstration and further development. Public deployment requires authorization, payment/order state synchronization, address snapshots, database migrations, test coverage, pagination, real security lifecycle features, and production configuration.

The highest-priority sequence is:

1. Implement role-based authorization.
2. Protect user, category, product, order-status, and payment-administration operations.
3. Synchronize payment success with order confirmation.
4. Snapshot addresses on orders.
5. Add future schema changes only as reviewed, versioned Flyway migrations.
6. Add database constraints and concurrency safeguards.
7. Add complete unit, integration, repository, and security tests.
8. Add pagination, filtering, sorting, CORS, rate limiting, Swagger/OpenAPI, and health checks.
9. Implement real payment verification or remove/mock the payment API before production use.
10. Add a tracked shipment and order-status history flow.
