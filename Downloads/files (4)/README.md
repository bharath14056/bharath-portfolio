# Bharath Kumar S — Premium Portfolio

A world-class, full-stack portfolio website for **Bharath Kumar S**, Computer Science Engineering student, Java Full Stack Developer, AR/VR Developer.

---

## 🚀 Live Demo

The frontend (`index.html`) can be served as a static site or integrated with the Spring Boot backend.

---

## 🗂 Project Structure

```
bharath-portfolio/
├── frontend/
│   └── index.html              # Complete portfolio (self-contained)
├── backend/
│   ├── src/main/java/com/bharath/portfolio/
│   │   ├── entity/             # ContactMessage.java
│   │   ├── dto/                # ContactRequest.java, ContactResponse.java
│   │   ├── repository/         # ContactRepository.java
│   │   ├── service/            # ContactService.java
│   │   ├── controller/         # ContactController.java, AdminController.java
│   │   ├── security/           # SecurityConfig.java, JwtUtil.java, JwtFilter.java
│   │   ├── exception/          # GlobalExceptionHandler.java
│   │   └── PortfolioApplication.java
│   ├── src/main/resources/
│   │   └── application.yml
│   └── pom.xml
├── docker-compose.yml
├── Dockerfile
└── README.md
```

---

## 🎨 Frontend Features

- **Dark Theme** with neon blue/purple accents
- **Glassmorphism** cards and overlays
- **Animated particle background** (Canvas)
- **Custom cursor** with trailing ring effect
- **Mouse glow** follow effect
- **Typing animation** (multi-title)
- **Scroll-triggered animations** (IntersectionObserver)
- **Loading screen** with progress bar
- **Scroll progress bar** at the top
- **Animated skill bars** on scroll
- **Counter animations** in stats section
- **Dark/Light mode toggle**
- **Back-to-top button**
- **Fully responsive** (mobile, tablet, desktop)

---

## ⚙️ Backend — Spring Boot

### Tech Stack
- Java 17+
- Spring Boot 3.x
- Spring Security + JWT
- Spring Data JPA
- PostgreSQL
- Lombok
- Maven

### API Endpoints

#### Public
| Method | Endpoint        | Description          |
|--------|-----------------|----------------------|
| POST   | /api/contact    | Submit contact form  |

#### Admin (JWT Protected)
| Method | Endpoint              | Description             |
|--------|-----------------------|-------------------------|
| POST   | /api/admin/login      | Admin login → JWT token |
| GET    | /api/contact          | List all messages        |
| GET    | /api/contact/{id}     | Get single message       |
| DELETE | /api/contact/{id}     | Delete a message         |
| GET    | /api/contact/export   | Export CSV               |

---

## 🗄 PostgreSQL Schema

```sql
CREATE TABLE contact_messages (
  id         BIGSERIAL PRIMARY KEY,
  name       VARCHAR(100) NOT NULL,
  email      VARCHAR(150) NOT NULL,
  subject    VARCHAR(200) NOT NULL,
  message    TEXT NOT NULL,
  created_at TIMESTAMP DEFAULT NOW()
);

CREATE TABLE admin_users (
  id       BIGSERIAL PRIMARY KEY,
  username VARCHAR(50) UNIQUE NOT NULL,
  password VARCHAR(255) NOT NULL
);
```

---

## 🐳 Docker

### docker-compose.yml

```yaml
version: '3.8'
services:
  db:
    image: postgres:15
    environment:
      POSTGRES_DB: portfolio_db
      POSTGRES_USER: portfolio_user
      POSTGRES_PASSWORD: your_secure_password
    ports:
      - "5432:5432"
    volumes:
      - pgdata:/var/lib/postgresql/data

  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/portfolio_db
      SPRING_DATASOURCE_USERNAME: portfolio_user
      SPRING_DATASOURCE_PASSWORD: your_secure_password
      JWT_SECRET: your_jwt_secret_key_min_256_bits
    depends_on:
      - db

volumes:
  pgdata:
```

### Dockerfile

```dockerfile
FROM eclipse-temurin:17-jdk-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN ./mvnw package -DskipTests

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## ☁️ AWS Deployment

### EC2 Setup

```bash
# 1. Launch EC2 (Ubuntu 22.04, t3.micro free tier)
# 2. Open ports: 22 (SSH), 80 (HTTP), 443 (HTTPS), 8080 (App)

# Install Docker
sudo apt update && sudo apt install -y docker.io docker-compose
sudo systemctl enable docker
sudo usermod -aG docker ubuntu

# Clone & Deploy
git clone https://github.com/bharath14056/portfolio
cd portfolio
docker-compose up -d
```

### RDS PostgreSQL Setup

1. Create RDS PostgreSQL 15 instance (Free tier: db.t3.micro)
2. Set DB name: `portfolio_db`
3. Note endpoint, username, password
4. Update `application.yml` with RDS endpoint
5. Add EC2 security group to RDS inbound rules

### application.yml (Production)

```yaml
spring:
  datasource:
    url: jdbc:postgresql://<RDS-ENDPOINT>:5432/portfolio_db
    username: ${DB_USER}
    password: ${DB_PASS}
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false

jwt:
  secret: ${JWT_SECRET}
  expiration: 86400000

server:
  port: 8080
```

---

## 🔒 Security

- JWT authentication on all `/api/admin/**` endpoints
- BCrypt password hashing for admin credentials
- CORS configured for production domain
- SQL injection prevention via JPA
- Input validation on all form fields

---

## 📦 Running Locally

```bash
# Start PostgreSQL
docker run -d -e POSTGRES_DB=portfolio_db -e POSTGRES_USER=user -e POSTGRES_PASSWORD=pass -p 5432:5432 postgres:15

# Run Spring Boot
cd backend
./mvnw spring-boot:run

# Serve frontend
open frontend/index.html
# OR
python3 -m http.server 3000
```

---

## 👤 Author

**Bharath Kumar S**  
📧 sbharathboobal2022@gmail.com  
📱 +91 7695833428  
🔗 [LinkedIn](https://www.linkedin.com/in/bharathkumar-s-14382030a)  
🐙 [GitHub](https://github.com/bharath14056)  
📍 Chennai, Tamil Nadu, India
