# E-Commerce Backend — Spring Boot

Covers: Register/Login (JWT), Product search & catalog, Cart, Checkout → Order,
Category & Product admin management, Redis caching, Swagger docs, Docker, and
Mockito/JUnit tests.

## Package structure

```
src/main/java/com/ecommerce/
 ├── controller     REST endpoints
 ├── service        business logic
 ├── repository     Spring Data JPA interfaces
 ├── entity         JPA entities (User, Product, Category, Cart, CartItem, Order, OrderItem, Payment, Address)
 ├── dto            request/response objects
 ├── mapper         entity <-> DTO conversion
 ├── exception      custom exceptions + global handler
 ├── security       JWT util, filter, UserDetailsService
 ├── config         Security, Swagger, Redis, DataSeeder
 ├── constants      shared constants
 └── EcommerceApplication.java
```

---

## Step 1 — Prerequisites

Install these before opening IntelliJ:
1. **JDK 21** — IntelliJ can also download this for you in Step 3.
2. **IntelliJ IDEA** (Community edition is fine).
3. **Docker Desktop** — for MySQL + Redis (or install MySQL/Redis natively if you prefer).
4. **Maven** — bundled with IntelliJ, no separate install needed.

## Step 2 — Open the project in IntelliJ

1. Extract/unzip the `ecommerce-backend` folder.
2. Open IntelliJ IDEA → `File → Open` → select the `ecommerce-backend` folder (the one containing `pom.xml`).
3. IntelliJ will detect it as a Maven project and prompt to **"Load Maven Project"** — click yes (or click the Maven refresh icon in the top-right panel if it doesn't prompt).
4. Wait for indexing + dependency download to finish (progress bar at bottom right).

## Step 3 — Configure the JDK

1. `File → Project Structure → Project`.
2. Set **SDK** to Java 21 (click "Add SDK → Download JDK" if you don't have one installed).
3. Set **Language level** to 21 (or "21 - Record patterns, pattern matching for switch").

## Step 4 — Enable annotation processing (required for Lombok)

1. `File → Settings → Build, Execution, Deployment → Compiler → Annotation Processors`.
2. Check **"Enable annotation processing"**.
3. Install the **Lombok plugin** if prompted: `File → Settings → Plugins → search "Lombok" → Install → Restart IDE`.

## Step 5 — Start MySQL and Redis

From the project root (a terminal inside IntelliJ works: `View → Tool Windows → Terminal`):

```bash
docker run -d --name ecommerce-mysql -e MYSQL_ROOT_PASSWORD=root -e MYSQL_DATABASE=ecommerce_db -p 3306:3306 mysql:8.0
docker run -d --name ecommerce-redis -p 6379:6379 redis:7-alpine
```

(Alternatively, run `docker-compose up -d mysql redis` — this only starts the DB and cache, not the app itself, so you can still run/debug the app from IntelliJ.)

Confirm both containers are up:
```bash
docker ps
```

## Step 6 — Run the application

1. Open `src/main/java/com/ecommerce/EcommerceApplication.java`.
2. Click the green ▶ run arrow next to the `main` method (or right-click the file → `Run 'EcommerceApplication'`).
3. On first run, `ddl-auto: update` creates all tables automatically in `ecommerce_db`.
4. Watch the console for: `Seeded default admin account -> admin@ecommerce.com / Admin@123` and `Tomcat started on port 8080`.

If port 3306/6379 conflicts with an existing local MySQL/Redis install, stop those services or change the ports in `application.yml` and the `docker run` commands to match.

## Step 7 — Try it out via Swagger

1. Open `http://localhost:8080/swagger-ui.html` in your browser.
2. Try `POST /api/auth/register` to create a customer account, or log in as the seeded admin:
   ```json
   { "email": "admin@ecommerce.com", "password": "Admin@123" }
   ```
3. Copy the `accessToken` from the response.
4. Click the **Authorize** button (top right of Swagger UI) → paste the token (just the token, Swagger adds "Bearer " for you) → Authorize.
5. Now you can call protected endpoints (`/api/cart`, `/api/checkout`, `/api/admin/**`) directly from the Swagger UI.

## Step 8 — Typical flow to test manually

1. `POST /api/admin/categories` (as admin) → create a category, e.g. `{"name": "Electronics"}`
2. `POST /api/admin/products` (as admin) → create a product using the returned `categoryId`
3. Register/login as a customer → `POST /api/cart` with `{"productId": 1, "quantity": 2}`
4. `POST /api/checkout` with `{"addressId": ...}` — note: you'll need an `Address` row first; there's no `/api/addresses` endpoint yet in this build (add one following the same controller→service→repository pattern used elsewhere — it's a good next exercise).
5. `GET /api/orders` to see your order history.

## Step 9 — Run the tests

Right-click `src/test/java/com/ecommerce/service/OrderServiceTest.java` → **Run 'OrderServiceTest'**, or from terminal:
```bash
mvn test
```
This exercises the checkout logic in isolation (stock decrement, empty-cart rejection, insufficient-stock rejection) using Mockito mocks — no real database needed.

## Step 10 — Run everything in Docker (app + MySQL + Redis together)

Once you're done developing and want to run the full stack in containers:
```bash
docker-compose up --build
```
This builds the app image from the `Dockerfile` and starts app + MySQL + Redis together, wired via the `docker` Spring profile (see `application.yml`).

---

## What's included vs. what's next

**Included in this build:** register/login (JWT), product search + admin CRUD, category CRUD, cart, checkout → order (atomic, with stock validation and coupon discount applied), order history, address book, coupons (admin CRUD + percentage/flat discount logic), product reviews (gated to delivered orders), admin dashboard (order counts, revenue, top products), Redis caching on products/categories, request logging filter, global exception handling, Swagger docs, Docker + docker-compose, GitHub Actions CI/CD (unit tests against real MySQL/Redis service containers, Docker image build+push), a Testcontainers integration test, and a full React (Vite) frontend covering every customer and admin flow — see `ecommerce-frontend/README.md`.

**Natural next additions** (same package pattern, just extend it):
- Payment integration (Razorpay/Stripe) — add a `PaymentService` calling the provider SDK, plus a webhook endpoint, and wire a payment step into the frontend checkout page
- Wishlist — mirror the `Cart`/`CartItem` pattern, both backend and a frontend page
- Refresh tokens (currently only a short-lived access token is issued)
- A paginated `GET /api/admin/orders` (all users) so the admin orders page doesn't require knowing the order ID
- Deploying: the GitHub Actions workflow pushes to Docker Hub — from there, Railway/Render can auto-deploy from that image, or set up an ECS/Fargate service on AWS pointing at the same image; `docker-compose.yml` also runs as-is on any VM with Docker installed

Happy to build any of these out next — just say which one.
