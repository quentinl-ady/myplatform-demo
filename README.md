<div align="center">

# MyPlatform Demo

**Full-stack demo of [Adyen for Platforms](https://docs.adyen.com/platforms/): Payments · Banking · Issuing · Capital**

Angular 17 &nbsp;•&nbsp; Spring Boot 3.2 &nbsp;•&nbsp; SQLite &nbsp;•&nbsp; Adyen Java API Library 40

</div>

---

## Overview

MyPlatform Demo simulates a **marketplace / SaaS platform** that onboards sub-merchants, collects payments, issues virtual cards, opens bank accounts and makes bank transfers, all with Adyen APIs in the TEST environment.

| Domain | Highlights |
|--------|-----------|
| **Onboarding & KYC** | Legal entities · Hosted Onboarding · Capabilities · KYC dev tool (documents, ToS, PCI) · Business lines · Company record import at sign-up |
| **Payments** | Stores with split configuration · Payment methods · Checkout sessions · Tokenization and token payments · Pay by Link · POS via Terminal API (cloud) |
| **Banking** | Bank accounts (IBAN / account number) · Balances · Transfers (regular & instant) with Confirmation of Payee and SCA (WebAuthn) · Auto-sweeps and their breakdown · Top-ups by direct debit, one-time or recurring |
| **Issuing** | Virtual cards (Visa / MC) · Lifecycle · Card data reveal · Transaction rules and limits · Transaction history · Test issued cards checkout |
| **Invoicing & accounting** | Invoices paid by Pay by Link, at a terminal or refunded online · Subscriptions · Supplier bills (SCA-approved batches or single-use cards) · Card expenses with receipts · Accounting journal, CSV and CAMT.053 exports · Demo data |
| **Platform Experience** | Transactions · Reports · Payouts · Disputes · Pay by Link · Capital |
| **Terminal apps** | Android apps to collect and refund invoices on Adyen payment terminals, see [android-terminal](android-terminal/README.md) |

---

## Quick start

Requirements: Java 17, Node.js 18+, and an Adyen TEST account with Balance Platform, LEM, Checkout and Management access.

### 1. Configure

The backend reads `backend/src/main/resources/application.properties`. For local development, put your values in `backend/src/main/resources/application-local.properties` (git-ignored): when present, it overrides `application.properties`. Each property can also be set by an environment variable, which takes precedence over both files:

| Property | Environment variable | Description |
|----------|----------------------|-------------|
| `adyen.balancePlatform` | `ADYEN_BALANCE_PLATFORM` | Balance platform name |
| `adyen.balancePlatformApiKey` | `ADYEN_BALANCE_PLATFORM_API_KEY` | Balance Platform API key |
| `adyen.lemApiKey` | `ADYEN_LEM_API_KEY` | Legal Entity Management API key |
| `adyen.pspApiKey` | `ADYEN_PSP_API_KEY` | Checkout / Management / Terminal API key |
| `adyen.merchantAccount` | `ADYEN_MERCHANT_ACCOUNT` | Merchant account |
| `adyen.clientKey` | `ADYEN_CLIENT_KEY` | Client key of the web SDK |
| `adyen.lemVersion` | `ADYEN_LEM_VERSION` | LEM API version (default `v4`) |
| `adyen.issuing.card-ranges` | `ADYEN_ISSUING_CARD_RANGES` | Card ranges in order of preference, `brandVariant:country:currency`, comma-separated (e.g. `visa_debit_f:FR:EUR,mc_credit_mco:GB:GBP`) |
| `adyen.issuing.pspApiKey`, `.merchantAccount`, `.clientKey`, `.userId` | `ADYEN_ISSUING_PSP_API_KEY`, `ADYEN_ISSUING_MERCHANT_ACCOUNT`, `ADYEN_ISSUING_CLIENT_KEY`, `ADYEN_ISSUING_USER_ID` | Credentials of the *Test issued cards* page |
| `adyen.report.user`, `adyen.report.password` | `ADYEN_REPORT_USER`, `ADYEN_REPORT_PASSWORD` | Report user that downloads the account statements |
| `spring.datasource.*` | `DATABASE_URL`, `DATABASE_DRIVER`, `DATABASE_USERNAME`, `DATABASE_PASSWORD`, `DATABASE_DIALECT` | Database (default: SQLite file `users.db`, created at first start) |

### 2. Run

```bash
cd backend && ./mvnw spring-boot:run     # http://localhost:8080
cd frontend && npm install && npm start  # http://localhost:4200
```

### 3. Webhooks

Send the standard webhooks and the balance platform transfer webhooks (`balancePlatform.transfer.created` and `.updated`) to `POST /api/webhooks/adyen`. Without them, for example locally, invoices and bills read their status from Adyen when their page opens.

---

## API keys and roles

The backend uses 4 API keys, each with its own `Client` bean in `AdyenClientConfig.java`. Roles to enable in the Customer Area (Settings > API credentials > Roles):

| Key | Roles |
|-----|-------|
| `adyen.lemApiKey` | Legal Entity Management API · Hosted Onboarding - Manage Onboarding Links · Manage Transfer Instruments · Authentication Sessions |
| `adyen.balancePlatformApiKey` | Balance Platform BCL API · Transfers API · Manage SCA Devices API · Bank Account Validation API · Confirmation of Payee API · Payment Instrument API (+ Reveal) · Transaction Rules API · Manage Card PIN API · Sweep Configuration API · Authentication Sessions |
| `adyen.pspApiKey` | Checkout webservice role · Recurring role · Management API - Stores, Payment methods, Split configuration (read and write), Terminals (read) · Adyen Payments Terminal API |
| `adyen.issuing.pspApiKey` | Checkout webservice role · Recurring role |

---

## Project structure

```
myplatform-demo/
├── backend/            Spring Boot: REST controllers, services (Adyen APIs + business logic), JPA entities
├── frontend/           Angular: one folder per page in src/app/, Playwright tests in e2e/
├── android-terminal/   Android apps for the payment terminals (native and WebView)
└── .github/workflows/  CI: backend compile, frontend build
```

## Tech stack

| Layer | Technology |
|-------|-----------|
| Frontend | Angular 17, Angular Material, `@adyen/adyen-web` 6, Platform Experience, KYC components, `@adyen/bpscaweb` |
| Backend | Spring Boot 3.2, `adyen-java-api-library` 40, Spring Data JPA, iText 8 (PDF), jose4j (JWT) |
| Database | SQLite by default, any JDBC database via `DATABASE_URL` |
| Terminal apps | Kotlin, Jetpack Compose, Retrofit |
