# Verification & Quality Assurance Report — Chitrangan Enterprises

## Automated Test Suite Coverage
Executed via `./mvnw clean test` against an isolated H2 database with Spring Security, CSRF, Multipart, OpenPDF, and JPA repositories active:

1. **Quotation Calculation & Business Logic** (`QuotationServiceTest`) — Verified itemized material/labour totals, discounts, GST calculation, and server-side total enforcement.
2. **Security & Role-Based Access Control** (`SecurityAccessTest`) — Verified anonymous blocks, CSRF token enforcement, `ADMIN` vs `CUSTOMER` vs `EMPLOYEE` vs `SUPPLIER` route isolation.
3. **Public Content & Rebranding** (`PublicAndContentIntegrationTest`) — Verified public home/catalog/gallery/contact endpoints and `Chitrangan Enterprises` default company branding.
4. **Profile Photo Security & Lifecycle** (`ProfilePhotoIntegrationTest`) — Verified:
   - Customer registration with optional multipart profile photo.
   - Profile photo upload, replacement, and removal (`/api/account/profile-photo`).
   - Rejection of forged/non-image files (magic-byte inspection).
   - Authenticated avatar serving (`/api/media/avatars/{userId}`) and default SVG fallback when no photo exists.
   - Admin viewing and managing user profile photos (`/api/admin/users/{id}/profile-photo`).
   - Cross-customer access prevention (customers cannot fetch other customers' private avatars).
5. **Phases 2–5 End-to-End Integration** (`EnterprisePhasesIntegrationTest`) — Verified:
   - Employee onboarding (with profile photo), task assignment, employee status update, work history, and team directory.
   - Supplier onboarding, material creation, stock-in/stock-out, automatic low-stock alert notifications, Purchase Order creation, supplier PO visibility, and automatic stock-in on PO receipt.
   - Invoice creation, partial and full payment recording, automatic balance/status calculation, Customer invoice access, and valid `%PDF-` binary output for branded Tax Invoice PDFs.
   - In-app notifications creation, unread counts, mark-as-read, and Admin analytics endpoint.

## Static Frontend & Rebranding Checks
- **JavaScript Syntax Verification**: All 8 frontend JS files (`core.js`, `app.js`, `site.js`, `portal.js`, `employee.js`, `supplier.js`, `admin.js`, `admin-modules.js`) validated with `node --check` — 0 syntax errors.
- **Static Asset Verification**: Every HTML asset reference (`/css/*`, `/js/*`, `/images/*`, `/favicon.svg`) verified to exist on disk.
- **Rebranding Audit**: Verified zero visible occurrences of the old company name across all public HTML pages, dashboards, PDFs, CSS/JS, and documentation (retaining only the internal legacy DB auto-migration check in `SettingsService.java`).

## Latest Verification Run (Sections 11–14 Complete)
- **Unit & Integration Tests**: `44 / 44` passing (`./mvnw clean test` — 0 failures, 0 errors, including `AnalyticsAndCmsIntegrationTest`).
- **Frontend JavaScript Syntax Check**: `10 / 10` files passed `node --check`.
- **Production JAR Package**: `./mvnw package -DskipTests` succeeded cleanly.

## AI Chatbot Phase Verification (2026-12-22)

- **JavaScript Syntax Check (`node --check`)**: 12/12 `.js` files passed (including `js/chatbot.js`, `admin/admin-ai.js`, and updated `js/site.js`).
- **Automated Tests (`./mvnw test`)**: **51/51 passed** (44 existing + 7 new in `AiChatbotIntegrationTest`):
  - `detectsEnglishHindiMarathiAndMixedStyles`
  - `providerClientCallsOpenAiCompatibleAndGeminiContractsAndHandles429` (real local HTTP mock server for OpenAI-compatible & Gemini contracts, tokens, cost, HTTP 429, unconfigured fallback)
  - `adminEndpointsRequireAdminAndNeverLeakApiKey`
  - `dynamicRagKnowledgeCrudAndLiveUpdateWorkEndToEnd`
  - `promptInjectionIsRefusedBeforeCallingAi`
  - `confirmedEnquirySubmissionCustomerIsolationFeedbackAndHumanHandover`
  - `rateLimitingBlocksExcessiveRequests`
- **Bugs Caught & Fixed by Verification**:
  1. Removed duplicate key `"संपर्क"` in `AiKnowledgeService.MULTILINGUAL_SYNONYMS`.
  2. Registered `ai.*` keys in `SettingsService.DEFAULTS` (and allowed longer `ai.behaviorInstructions`) so admin AI settings persist properly.
  3. Closed ownership bypass in `AiChatbotService.submitFeedback` by always invoking `verifyOwnership(...)` even when `sessionToken` matches.
- **Note on Live Provider Verification**: Live upstream Gemini/OpenAI API calls require setting `AI_API_KEY` in `config/local.env` or environment variables.
