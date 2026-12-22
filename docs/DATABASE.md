# Database Structure & Setup — Chitrangan Enterprises

## Overview
- **Engine**: MySQL 8.x (`utf8mb4_unicode_ci`)
- **ORM**: Hibernate 6.6 / Spring Data JPA
- **Schema Strategy**: `spring.jpa.hibernate.ddl-auto=update` — preserves all existing user records and tables while safely adding new nullable columns and Phase 2–5 tables.

---

## Core Tables (Phase 1 + Profile Photos)

| Table | Purpose | Key Columns / Updates |
|---|---|---|
| `app_users` | All authenticated users (`ADMIN`, `CUSTOMER`, `EMPLOYEE`, `SUPPLIER`) | `id`, `full_name`, `email` (unique), `phone`, `password_hash`, `role`, `company_name`, `address`, `enabled`, `created_at` + **New nullable columns**: `profile_photo_name`, `department`, `designation`, `specialization`, `gst_number`, `contact_person` |
| `site_settings` | Key-value company configuration | `setting_key` (PK), `setting_value` — includes `company.name` (default `Chitrangan Enterprises`, auto-migrates legacy `Chitrangan Engineers`), `company.gstin`, `company.address`, `company.phone`, `company.email`, etc. |
| `service_categories` | Public service categories | `id`, `name`, `slug`, `icon`, `description`, `sort_order`, `active` |
| `services` | Individual fabrication/engineering services | `id`, `category_id` (FK), `name`, `slug`, `description`, `sort_order`, `active` |
| `enquiries` | Customer quotation requests | `id`, `enquiry_no`, `customer_id` (FK), `title`, `services`, `description`, `site_address`, `status`, `priority`, `follow_up_date`, `admin_remarks`, `created_at` |
| `enquiry_attachments` | Drawings/files attached to enquiries | `id`, `enquiry_id` (FK), `stored_name`, `original_name`, `content_type`, `size_bytes` |
| `quotations` | Versioned quotations with server-side totals | `id`, `quotation_no`, `revision_no`, `enquiry_id` (FK), `status`, `material_cost`, `labour_cost`, `transportation`, `installation`, `other_charges`, `discount`, `subtotal`, `gst_percent`, `gst_amount`, `total`, `valid_until`, `terms` |
| `quotation_items` | Line items on quotations | `id`, `quotation_id` (FK), `cost_type`, `description`, `quantity`, `unit`, `unit_rate`, `amount` |
| `projects` | Active fabrication projects | `id`, `project_no`, `enquiry_id` (FK), `quotation_id` (FK), `customer_id` (FK), `title`, `status`, `progress_percent`, `contract_value`, `start_date`, `expected_completion`, `actual_completion` |
| `project_milestones` | Trackable project milestones | `id`, `project_id` (FK), `title`, `due_date`, `completed`, `completed_at` |
| `project_updates` | Customer-visible and internal progress updates | `id`, `project_id` (FK), `message`, `progress_percent`, `visible_to_customer`, `author`, `created_at` |
| `gallery_items` | Public project portfolio photographs | `id`, `title`, `category`, `description`, `image_name`, `published`, `featured` |
| `contact_messages` | Public contact form submissions | `id`, `name`, `email`, `phone`, `message`, `seen`, `created_at` |
| `audit_logs` | Immutable action audit trail | `id`, `actor`, `action`, `details`, `created_at` |

---

## Enterprise Tables (Phases 2–5)

| Table | Phase | Purpose | Key Columns & Relationships |
|---|---|---|---|
| `employee_tasks` | Phase 2 | Tasks assigned to employees | `id`, `task_no` (unique), `title`, `description`, `assigned_to_id` (FK → `app_users`), `project_id` (nullable FK → `projects`), `priority`, `status` (`PENDING`, `IN_PROGRESS`, `ON_HOLD`, `COMPLETED`, `CANCELLED`), `due_date`, `completed_at`, `work_notes`, `assigned_by`, `created_at` |
| `materials` | Phase 3 | Inventory material master | `id`, `sku` (unique), `name`, `category`, `unit`, `current_stock`, `reorder_level`, `unit_price`, `supplier_id` (nullable FK → `app_users`), `location`, `description`, `active`, `created_at` |
| `stock_transactions` | Phase 3 | Immutable stock movement ledger | `id`, `material_id` (FK → `materials`), `type` (`STOCK_IN`, `STOCK_OUT`, `ADJUSTMENT`), `quantity`, `balance_after`, `reference_no`, `notes`, `performed_by`, `created_at` |
| `purchase_orders` | Phase 3 | Supplier purchase orders | `id`, `po_no` (unique), `supplier_id` (FK → `app_users`), `status` (`ORDERED`, `RECEIVED`, `CANCELLED`), `order_date`, `expected_date`, `received_date`, `total_amount`, `notes`, `created_by`, `created_at` |
| `purchase_order_items` | Phase 3 | PO line items | `id`, `purchase_order_id` (FK → `purchase_orders`), `material_id` (nullable FK → `materials`), `description`, `quantity`, `unit`, `unit_price`, `amount` |
| `invoices` | Phase 4 | Customer GST tax invoices | `id`, `invoice_no` (unique), `customer_id` (FK → `app_users`), `project_id` (nullable FK → `projects`), `quotation_id` (nullable FK → `quotations`), `issue_date`, `due_date`, `status` (`UNPAID`, `PARTIALLY_PAID`, `PAID`, `OVERDUE`, `CANCELLED`), `subtotal`, `gst_percent`, `gst_amount`, `total_amount`, `paid_amount`, `balance_amount`, `notes`, `created_by`, `created_at` |
| `invoice_items` | Phase 4 | Invoice line items | `id`, `invoice_id` (FK → `invoices`), `description`, `quantity`, `unit`, `unit_rate`, `amount` |
| `payments` | Phase 4 | Customer payment receipts | `id`, `payment_no` (unique), `invoice_id` (FK → `invoices`), `amount`, `payment_date`, `method` (`BANK_TRANSFER`, `UPI`, `CHEQUE`, `CASH`, `CARD`), `reference_no`, `notes`, `recorded_by`, `created_at` |
| `notifications` | Phase 5 | In-app notifications per user | `id`, `recipient_id` (FK → `app_users`), `type`, `title`, `message`, `link`, `is_read`, `created_at` |

---

## File Storage Layout
Uploaded files are stored outside the classpath under the configured `app.upload.dir` (default `./uploads/`):
- `uploads/avatars/` — Customer, employee, supplier, and admin profile photos (UUID filenames, validated via magic bytes).
- `uploads/enquiries/` — Customer enquiry drawings and specification attachments.
- `uploads/gallery/` — Public gallery project photographs.

## Analytics & Website CMS Schema Additions (Sections 11–14)
Hibernate `ddl-auto=update` safely adds these tables and nullable columns without touching existing data:
- **`media_assets`**: Reusable CMS media library (`id`, `stored_name`, `original_name`, `content_type`, `size_bytes`, `alt_text`, `description`, `section_tag`, `uploaded_by`, `created_at`).
- **`cms_page_blocks`**: Draft & published JSON payloads for `homepage` and `about` (`id`, `block_key`, `draft_json`, `published_json`, `updated_by`, `published_at`, `updated_at`).
- **`testimonials`**: Customer testimonials (`id`, `author_name`, `role_or_company`, `project_or_place`, `quote`, `rating`, `photo_name`, `published`, `sort_order`, `created_at`).
- **`faq_items`**: Website FAQs (`id`, `question`, `answer`, `category`, `published`, `sort_order`, `created_at`).
- **`announcements`**: Scheduled website announcements (`id`, `title`, `message`, `link_text`, `link_url`, `active`, `start_date`, `end_date`, `created_at`).
- **`website_visits`**: Public page visit logs for live visitor analytics (`id`, `page_path`, `visitor_hash`, `visited_at`).
- **`service_items` additions**: `image_url` (VARCHAR 500, nullable), `featured` (BOOLEAN, default false).
- **`gallery_items` additions**: `completion_status` (VARCHAR 40), `completion_date` (DATE), `sort_order` (INT), `extra_images` (TEXT).

## AI Chatbot Tables (Additive)

- `chat_conversations` — Session token, optional authenticated `app_users` link, user type (`GUEST`/`CUSTOMER`), language, support/unanswered flags, timestamps.
- `chat_messages` — Sender (`USER`/`ASSISTANT`), content, language, JSON source refs, provider/model, prompt/completion tokens, estimated USD cost, latency, thumbs feedback (`UP`/`DOWN`), unanswered flag.
- `ai_knowledge_sources` — Admin-managed custom RAG knowledge entries (`title`, `category`, `content`, `source_url`, `active`).
- `human_support_requests` — Customer handover requests with `context_summary`, `status` (`OPEN`/`IN_PROGRESS`/`RESOLVED`), `admin_notes`, `handled_by`.
- `ai_enquiry_submissions` — Confirmed enquiries collected via chatbot, optionally linked to `enquiries` for authenticated customers.
- Safe AI config keys stored in `company_settings`: `ai.enabled`, `ai.welcomeMessage`, `ai.supportedLanguages`, `ai.modelOverride`, `ai.behaviorInstructions`, `ai.humanSupportAvailable`, `ai.humanSupportHours`, `ai.rateLimitPerMinute`, `ai.retentionDays`.
