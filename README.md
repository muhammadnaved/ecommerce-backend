# E-Commerce Backend Application


## Features

- **Product Management**: Full CRUD operations with soft delete, search, and filtering
- **User Management**: Role-based user system (USER, PREMIUM_USER, ADMIN)
- **Order Management**: Order creation with stock validation and inventory updates
- **Dynamic Discount System**: Strategy pattern implementation for flexible discount calculation
  - Premium users: 10% discount
  - High-value orders (>$500): Additional 5% discount
  - Discounts are stackable
- **JWT Authentication**: Stateless authentication with secure token-based access
- **Role-Based Access Control**: Fine-grained authorization for different user roles
- **Comprehensive Testing**: Unit and integration tests
- **API Documentation**: OpenAPI 3 (Swagger) documentation
- **Caching**: Redis-based caching for improved (Only for prod env and used in-memory local cache for dev and testing purpose)
- **Monitoring**: Spring Actuator for health checks and metrics
- **Docker Support**: Complete Docker and Docker Compose setup

## Technology Stack

- **Java 17** (LTS)
- **Spring Boot 3.2.0**
- **Spring Security** with JWT
- **Spring Data JPA**
- **PostgreSQL** (production) / **H2** (development)
- **Flyway** for database migrations
- **Redis** for caching
- **JUnit 5** & **Mockito** for testing
- **OpenAPI 3** (Swagger) for API documentation
- **Docker** & **Docker Compose**

## Project Structure

```
src/main/java/com/ecommerce/
├── config/              # Configuration classes (Security, Redis, OpenAPI)
├── controller/          # REST controllers
├── dto/                 # Data Transfer Objects (request/response)
├── entity/              # JPA entities
├── exception/           # Custom exceptions and global handler
├── repository/          # Data access layer
├── security/            # JWT and security components
└── service/             # Business logic
    └── discount/        # Discount strategy pattern implementations
```

## Prerequisites

- Java 17 or higher
- Maven 3.6+
- PostgreSQL 12+ (for production)
- Redis (optional, for caching)
- Docker & Docker Compose (optional)

## Getting Started

### Local Development

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd BE-Assignment
   ```

2. **Configure application properties**
   
   The application uses H2 in-memory database by default for development. No additional configuration needed.
   
   For PostgreSQL, create `application-prod.yml` or set environment variables:
   ```yaml
   spring:
     datasource:
       url: jdbc:postgresql://localhost:5432/ecommerce
       username: your_username
       password: your_password
   ```

3. **Set JWT Secret (Important!)**
   
   Set the JWT secret in `application.yml` or as environment variable:
   ```bash
   export JWT_SECRET=your-256-bit-secret-change-this-in-production-to-a-very-long-random-string
   ```

4. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```
   
   Or with Maven:
   ```bash
   mvn spring-boot:run
   ```

5. **Access the application**
   - API Base URL: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - API Docs: `http://localhost:8080/api-docs`
   - Actuator Health: `http://localhost:8080/actuator/health`
   - H2 Console (dev only): `http://localhost:8080/h2-console`

### Docker Setup

1. **Build and run with Docker Compose**
   ```bash
   docker-compose up --build
   ```

2. **Access the application**
   - API: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`

### Seed Data

The application includes seed data for testing:
- **Users**: `admin`, `premium_user`, `regular_user` (password: `password123`)
- **Products**: 8 sample products with various prices and quantities

**Note**: For production, change all default passwords!

## API Endpoints

### Authentication (`/api/auth`)

- `POST /api/auth/register` - Register a new user
- `POST /api/auth/login` - Login and get JWT token

### Products (`/api/products`)

- `GET /api/products` - Get all products (paginated)
- `GET /api/products/search` - Search products (name, price range, availability)
- `GET /api/products/{id}` - Get product by ID
- `POST /api/products` - Create product (ADMIN only)
- `PUT /api/products/{id}` - Update product (ADMIN only)
- `DELETE /api/products/{id}` - Delete product (ADMIN only)

### Orders (`/api/orders`)

- `POST /api/orders` - Create a new order
- `GET /api/orders/my-orders` - Get current user's orders
- `GET /api/orders` - Get all orders (ADMIN only)
- `GET /api/orders/{id}` - Get order by ID

### Users (`/api/users`)

- `GET /api/users/me` - Get current user profile
- `GET /api/users/{id}` - Get user by ID (ADMIN only)

## Authentication

The application uses JWT (JSON Web Tokens) for authentication.

### Getting a Token

1. Register or login:
   ```bash
   POST /api/auth/login
   {
     "username": "regular_user",
     "password": "password123"
   }
   ```

2. Use the token in subsequent requests:
   ```bash
   Authorization: Bearer <your-token>
   ```

### User Roles

- **USER**: Can view products and place orders (no discount)
- **PREMIUM_USER**: Can view products and place orders (10% discount)
- **ADMIN**: Full access to all resources, can manage products

## Discount Rules

The discount system uses the Strategy pattern for flexible discount calculation:

1. **Premium User Discount**: 10% discount for PREMIUM_USER role
2. **High-Value Order Discount**: 5% additional discount for orders > $500
3. **Stackable**: Both discounts can apply if conditions are met
4. **Calculation**: Discounts are calculated on the original order total

**Example**:
- Premium user places order of $600
- Premium discount: $60 (10% of $600)
- High-value discount: $30 (5% of $600)
- Total discount: $90
- Final total: $510

## Testing

### Run all tests
```bash
./mvnw test
```

### Run with coverage
```bash
./mvnw test jacoco:report
```

### Integration tests
Integration tests use H2 in-memory database and test the full request/response cycle.

## Database Migrations

Flyway handles database migrations automatically on application startup.

Migration files are located in `src/main/resources/db/migration/`:
- `V1__initial_schema.sql` - Creates all tables and indexes
- `V2__seed_data.sql` - Inserts seed data

## Configuration

### Environment Variables

- `SPRING_PROFILES_ACTIVE` - Active profile (dev/prod)
- `DATABASE_URL` - Database connection URL
- `DATABASE_USERNAME` - Database username
- `DATABASE_PASSWORD` - Database password
- `JWT_SECRET` - JWT signing secret (required)
- `JWT_EXPIRATION` - JWT expiration in milliseconds (default: 86400000 = 24 hours)
- `REDIS_HOST` - Redis host (default: localhost)
- `REDIS_PORT` - Redis port (default: 6379)

### Application Properties

Key configuration in `application.yml`:
- Pagination defaults
- Discount thresholds and rates
- CORS allowed origins
- Actuator endpoints

## Security Best Practices

- Password encryption with BCrypt (strength 12)
-  JWT token expiration
-  Role-based access control
-  Input validation on all endpoints
-  SQL injection prevention (JPA parameterized queries)
-  XSS prevention (Spring Security headers)
-  Environment-based configuration (no secrets in code)
-  Stateless authentication
-  CORS configuration
-  Exception handling with proper error messages

## Design Patterns Used

1. **Strategy Pattern**: Discount calculation system
2. **Repository Pattern**: Data access abstraction
3. **DTO Pattern**: Request/response separation
4. **Builder Pattern**: Entity construction
5. **Singleton Pattern**: Security context and configuration

## Architecture Decisions

1. **Layered Architecture**: Clear separation of concerns (Controller → Service → Repository)
2. **Clean Code**: SOLID principles, single responsibility
3. **Exception Handling**: Centralized with `@ControllerAdvice`
4. **Validation**: Bean Validation with clear error messages
5. **Caching**: Redis for frequently accessed data
6. **Soft Delete**: Products are soft-deleted to maintain data integrity
7. **Audit Fields**: Created/updated timestamps on all entities

## Performance Considerations

- Pagination for all list endpoints
- Redis caching for product listings
- Database indexes on frequently queried fields
- Lazy loading for entity relationships
- Connection pooling with HikariCP

## Monitoring

Spring Actuator provides monitoring endpoints:
- `/actuator/health` - Application health status
- `/actuator/metrics` - Application metrics
- `/actuator/info` - Application information

## Postman Collection

A ready-to-use Postman collection is provided to quickly exercise all APIs:

- **File**: `postman/Ecommerce_API.postman_collection.json`
- **How to use**:
  1. Open Postman → *Import* → *File*.
  2. Select `postman/Ecommerce_API.postman_collection.json`.
  3. Set the `{{baseUrl}}` variable to `http://localhost:8080`.
  4. Call one of the `Login` requests and copy the JWT into the `{{token}}` variable to authorize secured endpoints.

