# InventoryPro — Spring Boot + Hibernate
## MVC Web Application with Servlet Session Management

---

## HOW TO RUN IN NETBEANS (no typing needed)

### Step 1 — MySQL Setup (one time only)
1. Open MySQL Workbench
2. Open `setup.sql` from this folder
3. Run it (Ctrl+Shift+Enter)
   - Creates database `inventory_pro`
   - Creates all tables (Hibernate will also auto-update them)
   - Inserts users: admin/admin123 and staff/staff123

### Step 2 — Open Project in NetBeans
1. File → Open Project
2. Browse to this `InventorySpringBoot` folder
3. Click Open Project

### Step 3 — Run
- Right-click the project → **Run**
- OR press **F6**
- NetBeans calls `mvn spring-boot:run` automatically
- Embedded Tomcat starts on **port 8080**

### Step 4 — Open Browser
```
http://localhost:8080/login
```
- Login: **admin / admin123** (full access)
- Login: **staff / staff123** (read-only)

---

## PROJECT ARCHITECTURE

```
InventorySpringBoot/
│
├── pom.xml                          Spring Boot 3.2 + Hibernate + Security
│
├── setup.sql                        Run once in MySQL
│
└── src/main/
    ├── java/com/inventorypro/
    │   │
    │   ├── InventoryProApplication.java   @SpringBootApplication + @ServletComponentScan
    │   │                                  └─ starts embedded Tomcat, no external server needed
    │   │
    │   ├── model/                    Hibernate @Entity classes
    │   │   ├── Product.java          ← maps to `products` table
    │   │   ├── User.java             ← maps to `users` table
    │   │   ├── AuditLog.java         ← maps to `audit_logs` table
    │   │   └── Transaction.java      ← maps to `transactions` table
    │   │
    │   ├── repository/               Spring Data JPA (Hibernate auto-implements)
    │   │   ├── ProductRepository.java
    │   │   ├── UserRepository.java
    │   │   ├── TransactionRepository.java
    │   │   └── AuditLogRepository.java
    │   │
    │   ├── service/
    │   │   └── ProductService.java   Business logic layer (@Service)
    │   │
    │   ├── config/
    │   │   ├── SecurityConfig.java           Spring Security: login/logout/session
    │   │   └── CustomUserDetailsService.java Loads user from DB for authentication
    │   │
    │   ├── controller/               Spring MVC @Controller (MVC pattern)
    │   │   ├── LoginController.java  GET /login, GET /products
    │   │   ├── ProductController.java /product/add, /product/edit, /product/save, /product/delete
    │   │   ├── TransactionController.java /transactions GET+POST
    │   │   └── AuditController.java  /auditlog GET
    │   │
    │   └── servlet/                  Legacy @WebServlet (session management demo)
    │       ├── LoginServlet.java     GET+POST /servlet/login
    │       ├── LogoutServlet.java    GET /servlet/logout
    │       ├── ProductServlet.java   GET+POST /servlet/products
    │       ├── TransactionServlet.java GET+POST /servlet/transactions
    │       └── AuditServlet.java     GET /servlet/auditlog
    │
    ├── resources/
    │   └── application.properties   DB config, Hibernate settings, JSP resolver
    │
    └── webapp/
        ├── WEB-INF/jsp/              JSP views (rendered by embedded Tomcat/Jasper)
        │   ├── login.jsp
        │   ├── products.jsp
        │   ├── addProduct.jsp
        │   ├── transactions.jsp
        │   └── auditlog.jsp
        └── css/
            └── style.css

```

---

## TWO WAYS TO ACCESS THE APP

### Via Spring MVC Controllers (primary):
| URL | What it does |
|-----|-------------|
| `http://localhost:8080/login` | Login page |
| `http://localhost:8080/products` | Product list |
| `http://localhost:8080/product/add` | Add product |
| `http://localhost:8080/transactions` | Transactions |
| `http://localhost:8080/auditlog` | Audit log |
| `http://localhost:8080/logout` | Logout |

### Via Legacy Servlets (inside same embedded Tomcat):
| URL | Servlet class |
|-----|--------------|
| `http://localhost:8080/servlet/login` | LoginServlet |
| `http://localhost:8080/servlet/products` | ProductServlet |
| `http://localhost:8080/servlet/transactions` | TransactionServlet |
| `http://localhost:8080/servlet/auditlog` | AuditServlet |
| `http://localhost:8080/servlet/logout` | LogoutServlet |

---

## KEY CONCEPTS DEMONSTRATED

### Spring MVC (Model-View-Controller)
- **Model**: Hibernate entities + ProductService
- **View**: JSP files in `/WEB-INF/jsp/`
- **Controller**: `@Controller` classes handle HTTP requests

### Hibernate / JPA
- `@Entity` maps Java classes to DB tables
- `JpaRepository` auto-implements CRUD (no SQL needed)
- `spring.jpa.hibernate.ddl-auto=update` auto-creates tables

### Servlet Session Management
- `req.getSession(true)` — create new session
- `session.setAttribute(key, value)` — store data
- `session.setMaxInactiveInterval(1800)` — 30-min timeout
- `session.invalidate()` — destroy on logout

### Spring Security
- Custom login form at `/login`
- `CustomUserDetailsService` loads users from DB
- Session-based authentication
- Role-based access (ADMIN / STAFF)
