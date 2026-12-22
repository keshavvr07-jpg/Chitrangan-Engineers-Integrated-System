<<<<<<< HEAD
# Chitrangan Enterprises — Integrated Management System

A full-stack industrial fabrication & engineering website and enterprise operations platform built with **Java 17**, **Spring Boot 3.5.6**, **Spring Security**, **Spring Data JPA / Hibernate**, **MySQL**, **OpenPDF**, **Bootstrap 5**, and **Chart.js**.

---

## Key Capabilities (Phases 1–5 Complete)

### Phase 1 — Public Website, Rebranding & Profile Photos
- **Complete Rebranding**: Consistently branded as **Chitrangan Enterprises** across the public website, all 4 role portals, PDF documents, settings, and documentation.
- **Bright, Modern Industrial UI/UX**: Warm ivory (`#F8F6F1`) and crisp white surfaces paired with deep steel navy (`#1E3243`), muted copper/bronze (`#B56F3C`), and sage green (`#2E6A4E`) accents, responsive layouts, and optimized local industrial photography (`/images/*.jpg`) with graceful fallbacks.
- **Public Pages**: Home (`/`), About Us (`/about.html`), Services & Service Detail (`/services.html`, `/service.html`), Project Gallery (`/projects.html`), Team (`/team.html`), Contact Us (`/contact.html`), Online Quotation Request (`/quote.html`), Login & Registration (`/login.html`, `/register.html`).
- **Customer & Employee Profile Photos**:
  - Optional upload during customer registration and employee onboarding.
  - View, preview, upload, replace, and remove in Profile Settings (`/portal/#/profile`, `/employee/#/profile`, `/supplier/#/profile`, `/admin/#/profile`).
  - Displayed in navigation bars, dashboard welcome banners, employee directories, and Admin management tables.
  - Admin can view and manage user profile photos directly from Customer and Employee edit modals.
  - Secure file storage (`uploads/avatars/`) with magic-byte validation (JPG, PNG, WebP), 5 MB limit, UUID filenames, path-traversal prevention, authenticated serving (`/api/media/avatars/{userId}`), and consistent SVG default avatar fallback (`/images/default-avatar.svg`).

### Phase 2 — Employee & Supplier Management
- **Role-Based Portals**: Dedicated dashboards with strict server-side role isolation:
  - **Admin Console** (`/admin/index.html`) — `ADMIN`
  - **Customer Portal** (`/portal/index.html`) — `CUSTOMER`
  - **Employee Portal** (`/employee/index.html`) — `EMPLOYEE`
  - **Supplier Portal** (`/supplier/index.html`) — `SUPPLIER`
- **Employee Management & Task Tracking**: Onboard employees (with department, designation, specialization, and optional profile photo), assign project or shop-floor tasks, track statuses (`PENDING`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`), record work notes, and review completed work history and team directory.
- **Supplier Management**: Manage supplier accounts (company, contact person, GSTIN, materials supplied) and provide suppliers read-only visibility into their Purchase Orders.

### Phase 3 — Inventory & Purchasing
- **Material Catalogue & Stock Ledger**: Track raw materials (SKU, category, unit, current stock, reorder level, unit price, storage bay, preferred supplier).
- **Stock Movements**: Record `STOCK_IN`, `STOCK_OUT`, and `ADJUSTMENT` movements with immutable balance-after audit entries and automatic **low-stock alerts** when stock reaches or falls below reorder level.
- **Purchase Orders**: Issue multi-line Purchase Orders to suppliers, track `ORDERED` / `RECEIVED` / `CANCELLED` statuses, and automatically credit linked material stock on PO receipt.

### Phase 4 — Finance, Billing & Branded PDF Documents
- **Customer Invoicing**: Create standalone invoices or convert any accepted quotation into a GST tax invoice in one click.
- **Payment Tracking**: Record full or partial payments (`BANK_TRANSFER`, `UPI`, `CHEQUE`, `CASH`, `CARD`) with automatic status updates (`UNPAID`, `PARTIALLY_PAID`, `PAID`) and balance calculations.
- **Company-Branded PDFs (OpenPDF)**: Download print-ready **Quotation PDFs** and **Tax Invoice PDFs** (with Chitrangan Enterprises header, GSTIN, itemized line tables, GST breakdown, and payment summary) from both Admin Console and Customer Portal.

### Phase 5 — In-App Notifications, Analytics & Documentation
- **In-App Notifications**: Real-time unread count badges and notification feeds for all 4 roles triggered automatically on quotation sends/decisions, task assignments/updates, low-stock alerts, purchase orders, invoices, and payments.
- **Admin Overview Charts**: Interactive Chart.js visualizations for Operations Breakdown and Billing & Collections alongside live KPI cards.

---

## Tech Stack & Requirements
- **Java**: 17+
- **Framework**: Spring Boot 3.5.6 (Web, Security, Validation, Data JPA)
- **Database**: MySQL 8.x (production/local) · H2 in-memory (automated test suite)
- **PDF Engine**: OpenPDF 2.0.3 (`com.github.librepdf:openpdf`)
- **Build Tool**: Maven Wrapper (`./mvnw` / `mvnw.cmd`)
- **Frontend**: HTML5, Bootstrap 5.3, Bootstrap Icons, Chart.js 4, Vanilla ES6+

---

## Quick Start (Local MySQL)

1. **Create the MySQL Database**:
   ```sql
   CREATE DATABASE IF NOT EXISTS chitrangan_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
   *(Or run `database/create-database.sql`.)*

2. **Configure Database Credentials**:
   Edit `src/main/resources/application.properties` or set environment variables:
   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/chitrangan_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata
   spring.datasource.username=root
   spring.datasource.password=your_mysql_password
   ```
   *(Schema tables and new columns are created/updated safely via `spring.jpa.hibernate.ddl-auto=update` without deleting existing data.)*

3. **Run the Application**:
   ```bash
   ./mvnw spring-boot:run
   ```
   Or build and run the executable JAR:
   ```bash
   ./mvnw clean package -DskipTests
   java -jar target/fabrication-app.jar
   ```

4. **Open in Browser**:
   - Public Website: `http://localhost:8080/`
   - Sign In: `http://localhost:8080/login.html`

   Default seeded Admin credentials (change immediately after first login):
   - Configured via `app.admin.email` / `app.admin.password` in `application.properties`.

---

## Running Automated Tests

The test suite uses an isolated H2 database and covers authentication, role-based access control, CSRF protection, quotations, profile photo upload/validation/security, employee tasks, inventory & purchase orders, invoices/payments, PDF generation, and notifications:

```bash
./mvnw test
```

---

## Documentation
- **[Database Schema & Migration Guide](docs/DATABASE.md)**
- **[REST API Reference](docs/API.md)**
- **[Verification & QA Report](docs/VERIFICATION.md)**

## Advanced Admin Analytics & Website CMS (Sections 11–14)
- **Analytics & Reports (`#/analytics`)**: Live MySQL-driven KPIs with previous-period deltas, Today/Weekly/Monthly/Yearly/All/Custom date filters, auto-refresh toggle, 7 interactive Chart.js visualizations (Line Revenue, Bar Enquiries & Quotations, Donut Quotation Status, Pie Project Categories, Area Sales Trends, Inventory Stock Levels, Employee Task Completion Progress + Website Visits), and downloadable **PDF** and **Excel/CSV** reports.
- **Website Management CMS (`#/cms/*`)**: Manage Company Information & Logo, Homepage Editor (hero, CTA buttons, promo banner, stats, section visibility & ordering with Draft/Publish/Preview), About Us Editor (intro, history, mission, vision, achievements, certifications, infrastructure, team, photo), Services (images & featured flag), Project Gallery (completion status, date, ordering, multi-photo uploads), Testimonials (with customer photos), FAQs & Announcements, Reusable Media Library, and Contact & Social Links — all persisted in MySQL with full audit logging.
- **Upgraded Admin Console**: Collapsible desktop sidebar, grouped Website Management submenu, topbar Global Search (`/api/admin/search`), Quick Actions menu, Notification Center, and mobile-responsive layout.

## Advanced AI Chatbot

Chitrangan Enterprises includes a secure, multilingual (English, Hindi, Marathi), MySQL-grounded AI chatbot across the public website and Customer Portal, with a full Admin management console (`#/ai-chatbot`).

> **Note:** No payment gateway (Razorpay, UPI, cards) was added in this phase.

### Required Environment Variables (Live AI)

Set these in `config/local.env` (never commit real API keys) or in your system environment:

```properties
AI_PROVIDER=gemini                 # gemini | openai (supports OpenAI-compatible endpoints)
AI_API_KEY=your_api_key_here       # kept strictly server-side; never exposed in JS or admin APIs
AI_MODEL=gemini-2.0-flash          # e.g. gemini-2.0-flash or gpt-4o-mini
AI_BASE_URL=                       # optional custom base URL
AI_TIMEOUT_SECONDS=25
AI_MAX_TOKENS=900
AI_TEMPERATURE=0.3
AI_INPUT_COST_PER_1K=0.0001
AI_OUTPUT_COST_PER_1K=0.0004
```

When `AI_API_KEY` is not set or the upstream provider is unavailable/rate-limited, the chatbot gracefully falls back to verified live data from MySQL (`company_settings`, published CMS content, active services, gallery, FAQs, announcements, and custom RAG knowledge sources) and clearly informs the user that live AI is temporarily unavailable.

### Key Capabilities

- **Dynamic MySQL RAG**: Updates to company info, services, FAQs, gallery, announcements, and admin Knowledge Sources reflect immediately with zero hardcoded prompts.
- **Multilingual**: Auto-detects English, Hindi (Devanagari & Hinglish), and Marathi (Devanagari & Minglish), plus manual language switcher preserving conversation context.
- **Smart Enquiry Collection**: Collects customer details, displays a summary for confirmation, and only persists/links an enquiry after explicit confirmation (`confirmed: true`).
- **Secure Customer Portal Queries**: Signed-in `ROLE_CUSTOMER` users can ask about their own enquiries, projects, and invoices with strict ownership checks.
- **Human Support Handover**: Saves context summaries, notifies admins, and tracks `OPEN` / `IN_PROGRESS` / `RESOLVED` status without falsely claiming live agents are online.
- **Admin Console (`#/ai-chatbot`)**: Usage & cost analytics, conversation transcript viewer, collected enquiries, human support tracking, custom RAG knowledge CRUD, and safe AI settings (never secrets).
=======
# Chitrangan-Engineers-Integrated-System
>>>>>>> 29c33b30fc471d9674796adc988090af3341fc73
