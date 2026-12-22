# REST API Documentation — Chitrangan Enterprises

All state-changing endpoints (`POST`, `PUT`, `DELETE`) require a valid CSRF token obtained from `GET /api/csrf` and sent in the header returned by `headerName` (default `X-XSRF-TOKEN`).

---

## 1. Public & Authentication (`/api/public/**`, `/api/auth/**`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/csrf` | Public | Returns CSRF `token` and `headerName`. |
| `GET` | `/api/public/home` | Public | Settings, active service categories, and featured gallery items. |
| `GET` | `/api/public/catalog` | Public | Active service categories and services. |
| `GET` | `/api/public/gallery` | Public | Published gallery projects. |
| `POST` | `/api/public/contact` | Public | Submit contact form message. |
| `POST` | `/api/auth/register` | Public | Register customer account (supports `application/json` or `multipart/form-data` with `data` JSON part + optional `photo` file). |
| `POST` | `/api/auth/login` | Public | Form login (`email`, `password`). |
| `POST` | `/api/auth/logout` | Authenticated | Signs out and invalidates session. |
| `GET` | `/api/auth/me` | Public | Current session user (`authenticated`, `id`, `name`, `email`, `role`, `hasProfilePhoto`, `profilePhotoUrl`). |

---

## 2. Account, Profile Photos & Notifications (`/api/account/**`, `/api/media/**`)
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/account/profile` | Authenticated | Current user's full profile. |
| `PUT` | `/api/account/profile` | Authenticated | Update name, phone, company, address. |
| `POST` | `/api/account/password` | Authenticated | Change password. |
| `POST` | `/api/account/profile-photo` | Authenticated | Upload or replace profile photo (`multipart/form-data`, `photo`, JPG/PNG/WebP ≤ 5 MB). |
| `DELETE` | `/api/account/profile-photo` | Authenticated | Remove profile photo and revert to default avatar. |
| `GET` | `/api/media/avatars/{userId}` | Authenticated | Serves user avatar with role-based access check and `/images/default-avatar.svg` fallback. |
| `GET` | `/api/account/notifications?limit=30` | Authenticated | List recent in-app notifications. |
| `GET` | `/api/account/notifications/unread-count` | Authenticated | Returns `{ "unread": N }`. |
| `POST` | `/api/account/notifications/{id}/read` | Authenticated | Mark a notification as read. |
| `POST` | `/api/account/notifications/read-all` | Authenticated | Mark all notifications as read. |

---

## 3. Customer Portal (`/api/customer/**` — `CUSTOMER`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/customer/dashboard` | Enquiry counts, awaiting quotations, active projects. |
| `GET` | `/api/customer/enquiries` | Customer's own enquiries. |
| `GET` | `/api/customer/enquiries/{id}` | Enquiry details, attachments, and quotations. |
| `POST` | `/api/customer/enquiries` | Submit new enquiry (multipart with optional attachments). |
| `POST` | `/api/customer/quotations/{id}/decision` | `ACCEPT`, `REJECT`, or `REQUEST_REVISION`. |
| `GET` | `/api/customer/quotations/{id}/pdf` | Download branded Quotation PDF. |
| `GET` | `/api/customer/projects` | Customer's projects. |
| `GET` | `/api/customer/projects/{id}` | Project milestones and customer-visible updates. |
| `GET` | `/api/customer/invoices` | Customer's invoices and payment history. |
| `GET` | `/api/customer/invoices/{id}/pdf` | Download branded Tax Invoice PDF. |

---

## 4. Employee Portal (`/api/employee/**` — `EMPLOYEE`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/employee/dashboard` | Task KPIs and active tasks assigned to the employee. |
| `GET` | `/api/employee/tasks` | All tasks assigned to the signed-in employee. |
| `PUT` | `/api/employee/tasks/{id}/status` | Update task status (`PENDING`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`) and work notes. |
| `GET` | `/api/employee/history` | Completed task work history. |
| `GET` | `/api/employee/colleagues` | Active employee team directory (with profile photos, department, designation). |

---

## 5. Supplier Portal (`/api/supplier/**` — `SUPPLIER`)
| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/supplier/dashboard` | PO counts, total order value, and recent purchase orders. |
| `GET` | `/api/supplier/purchase-orders` | All purchase orders issued to the signed-in supplier. |
| `GET` | `/api/supplier/purchase-orders/{id}` | Detailed purchase order and line items. |

---

## 6. Admin Console (`/api/admin/**` — `ADMIN`)
- **Overview & Analytics**: `GET /api/admin/dashboard`, `GET /api/admin/analytics`, `GET /api/admin/activity`
- **User Profile Photos**: `POST /api/admin/users/{id}/profile-photo`, `DELETE /api/admin/users/{id}/profile-photo`
- **Customers**: `GET/PUT/DELETE /api/admin/customers/**`
- **Employees**: `GET/POST/PUT/DELETE /api/admin/employees/**` (`POST` supports JSON or multipart `data`+`photo`), `GET /api/admin/employees/all`
- **Suppliers**: `GET/POST/PUT/DELETE /api/admin/suppliers/**`, `GET /api/admin/suppliers/all`
- **Tasks**: `GET/POST/PUT/DELETE /api/admin/tasks/**`
- **Enquiries, Quotations & Projects**: `GET/PUT /api/admin/enquiries/**`, `POST/PUT /api/admin/quotations/**`, `GET /api/admin/quotations/{id}/pdf`, `POST /api/admin/quotations/{id}/project`, `POST /api/admin/quotations/{id}/invoice`, `GET/PUT/POST /api/admin/projects/**`
- **Inventory & Purchasing**: `GET /api/admin/inventory/summary`, `GET /api/admin/inventory/transactions`, `GET/POST/PUT /api/admin/materials/**`, `POST /api/admin/materials/{id}/stock`, `GET /api/admin/materials/{id}/transactions`, `GET/POST /api/admin/purchase-orders/**`, `POST /api/admin/purchase-orders/{id}/receive`, `POST /api/admin/purchase-orders/{id}/cancel`
- **Finance & Billing**: `GET /api/admin/finance/summary`, `GET/POST /api/admin/invoices/**`, `POST /api/admin/invoices/{id}/payments`, `POST /api/admin/invoices/{id}/cancel`, `GET /api/admin/payments`, `GET /api/admin/invoices/{id}/pdf`
- **Website & Settings**: `GET/POST/PUT/DELETE /api/admin/catalog`, `/api/admin/categories/**`, `/api/admin/services/**`, `/api/admin/gallery/**`, `/api/admin/messages/**`, `GET/PUT /api/admin/settings`

## Analytics, Global Search & Website CMS Endpoints (Sections 11–14)
- **Analytics & Search (`ROLE_ADMIN` only)**:
  - `GET /api/admin/analytics/detailed?range=TODAY|WEEK|MONTH|YEAR|ALL|CUSTOM&from=YYYY-MM-DD&to=YYYY-MM-DD`
  - `GET /api/admin/analytics/export/pdf?range=...&from=...&to=...`
  - `GET /api/admin/analytics/export/csv?range=...&from=...&to=...`
  - `GET /api/admin/search?q=...`
- **Website Management CMS (`ROLE_ADMIN` only)**:
  - `GET/POST /api/admin/cms/media`, `PUT/DELETE /api/admin/cms/media/{id}`, `POST /api/admin/cms/media/{id}/file`
  - `POST/DELETE /api/admin/cms/company-logo`
  - `GET/PUT /api/admin/cms/blocks/{key}` (`homepage` | `about`), `POST /api/admin/cms/blocks/{key}/publish`, `POST /api/admin/cms/blocks/{key}/discard`
  - `GET/POST/PUT/DELETE /api/admin/cms/testimonials/**` (JSON or multipart `data` + `photo`)
  - `GET/POST/PUT/DELETE /api/admin/cms/faqs/**`
  - `GET/POST/PUT/DELETE /api/admin/cms/announcements/**`
- **Public CMS & Visit Tracking**:
  - `GET /api/public/cms?preview=false|true` (`preview=true` honored only for authenticated `ROLE_ADMIN`)
  - `GET /api/public/media/{id}`, `GET /api/public/testimonials/{id}/photo`
  - `POST /api/public/visit`

## AI Chatbot API

### Public / Authenticated Customer (`/api/public/ai/**`)
- `GET /api/public/ai/config` — Public widget configuration (never exposes API keys).
- `GET /api/public/ai/history?sessionToken=` — Conversation history (ownership enforced).
- `POST /api/public/ai/chat` — Send message `{ sessionToken, message, language }`; enforces prompt-injection defense and rate limits.
- `POST /api/public/ai/clear?sessionToken=` — Clear conversation (ownership enforced).
- `POST /api/public/ai/messages/{id}/feedback?sessionToken=` — Submit `UP`/`DOWN` feedback (ownership enforced).
- `POST /api/public/ai/enquiries` — Submit confirmed enquiry (`confirmed: true` required; links real `Enquiry` for `ROLE_CUSTOMER`).
- `POST /api/public/ai/support` — Request human support handover and notify admins.

### Admin Management (`/api/admin/ai/**`, `ROLE_ADMIN` only)
- `GET /api/admin/ai/analytics` — Conversation, satisfaction, token, and estimated USD cost analytics.
- `GET /api/admin/ai/conversations` & `GET /api/admin/ai/conversations/{id}` — Search/filter and transcript viewer.
- `GET /api/admin/ai/enquiries` — Collected AI enquiries.
- `GET /api/admin/ai/support` & `PUT /api/admin/ai/support/{id}` — Human support request management.
- `GET/POST /api/admin/ai/knowledge` & `PUT/DELETE /api/admin/ai/knowledge/{id}` — Custom RAG knowledge CRUD.
- `GET/PUT /api/admin/ai/config` — Safe AI configuration (never reads or accepts `apiKey`).
