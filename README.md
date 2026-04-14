# Inventory Pro – NLP‑Driven Inventory Management System

## Overview
Inventory Pro is a multi‑layer, AI‑augmented inventory management system for small and medium businesses. It includes three independent layers sharing a single MySQL database:

- **JavaFX Desktop App** – Rich client with NLP query, demand forecasting, anomaly detection
- **Jakarta Servlet Web App** – Lightweight browser interface (MVC, JSP)
- **Spring Boot Web App** – Modern web app with Spring Security, JPA, YOLOv8 visual audit

## Key Features

### AI Modules (Desktop)
- NLP Query Engine – plain English to SQL using Ollama (llama3.2)
- Demand Forecasting – Hybrid Prophet + XGBoost (7‑day forecasts + XAI)
- Anomaly Detection – Isolation Forest + rule‑based fallback

### Spring Boot & Web Modules
- Visual Inventory Audit – YOLOv8n real‑time object detection
- KPI Dashboard – total products, low stock, inventory value
- Audit Log – tamper‑visible action log
- Role‑Based Access Control (ADMIN / STAFF)

### Common Features
- Product CRUD, transaction management (IN/OUT/ADJUSTMENT)
- CSV bulk import with preview
- Low stock alerts (red highlighting)

## Technology Stack

| Layer | Technologies |
|-------|---------------|
| Desktop | Java 21, JavaFX 21, Maven, Ollama, JDBC |
| Servlet Web | Jakarta Servlet 6.0, JSP, Tomcat |
| Spring Boot | Spring Boot 3, Spring MVC, Spring Data JPA, Spring Security, Hibernate |
| AI Microservices | Python 3.10, Flask, Prophet, XGBoost, Scikit‑learn, YOLOv8n, OpenCV |
| Database | MySQL 8.0 |

## Repository Structure

InventoryProRoot/
├── InventoryPro/ # JavaFX desktop app
├── InventoryWebApp/ # Jakarta Servlet web app
├── InventoryProSpringBoot/ # Spring Boot web app
├── MLService/ # Python Flask microservices
├── database/ # MySQL schema SQL files
└── dataset/ # Sample CSV files


## Quick Start

1. **Database** – Run `database/schema.sql` in MySQL
2. **Spring Boot** – `cd InventoryProSpringBoot && mvn spring-boot:run`
   - URL: `http://localhost:9090/login`
   - Credentials: `admin/admin123` or `staff/staff123`
3. **Servlet App** – `cd InventoryWebApp && mvn tomcat7:run`
4. **JavaFX** – Open `InventoryPro` in NetBeans and run `MainApp.java`
5. **AI Microservices** (optional) – `cd MLService && python app.py`

## Author
Abhay Verma (25MCA1070) – VIT Chennai  
Under the guidance of Dr. Jeya Mala, SCOPE

## Future Work
- REST API with Swagger, JWT authentication
- Docker containerisation
- CI/CD with GitHub Actions
- Cloud deployment (AWS/Azure)
