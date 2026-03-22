# TRAVA — Intelligent Travel Platform

> A full-stack travel booking web application built with Symfony 6.4, featuring AI-powered route planning, Stripe payments, and a complete back-office management suite.

**Academic Project · PIDEV 3A59 · Esprit School of Engineering · 2025–2026**

---

## Platform Overview

![TRAVA Homepage](docs/screenshots/home.png)

TRAVA is a travel platform where users can search and book transport, accommodations, guided tours, and get AI-generated travel recommendations — all from one interface. Admins manage everything from a dedicated back-office with full CRUD, live search, and export tools.

---

## Admin Back-Office

![Admin Dashboard](docs/screenshots/admin_dashboard.png)

The admin dashboard gives a real-time overview of all platform activity — registered users, role distribution, and recent signups. Every module has its own dedicated management interface.

---

## Transport Management

![Transport BackOffice](docs/screenshots/transport_backoffice.png)

Admins can create, edit, filter, and export transport entries (planes, trains, buses, ferries, car rentals). Each transport shows company name, type badge, route, price, capacity, schedules, and creation date. The list supports multi-field filtering, CSV/PDF export, and date range search.

---

## AI Route Planner

![AI Route Planner](docs/screenshots/ai_planner.png)

The AI route planner (powered by Groq API) analyzes available transports and recommends the optimal route for a given destination. It shows confidence level, recommended departure city, and all matching direct routes with prices — explained in natural language.

---

## Stripe Payment Integration

![Stripe Payment](docs/screenshots/stripe_payment.png)

Transport bookings are processed through Stripe. Users select passengers and departure date, then complete payment through Stripe checkout — supporting Visa, Mastercard, and Link.

---

## Booking Confirmation

![Booking Confirmed](docs/screenshots/booking_confirmed.png)

After a successful payment, users receive a unique reservation reference (e.g. `TRX-20260322-999B`) with full trip details — route, date, passenger count, company name, and total paid. A confirmation email is sent automatically.

---

## Key Features

**For Travelers**

- Search and book transport with multi-filter search
- Browse and reserve hotel rooms with real-time availability
- Explore destinations with live weather data
- Book guided tours with Stripe payment
- Private messaging with guide after booking
- AI-powered travel recommendations with feedback system
- Personal reservation dashboard with cancellation policy

**For Admins**

- Full CRUD for all 6 modules with paginated, searchable tables
- AJAX live search across all modules
- Transport KPI dashboard with statistics by type
- Export to CSV and PDF
- Reservation status tracking and management
- Voucher code system

**AI & Integrations**

- Groq API — AI route planner for optimal transport suggestions
- OpenAI — user profile summaries and feedback sentiment analysis
- OpenWeather — live weather on destination pages
- Stripe — secure payment processing
- Google/Facebook OAuth2 — social login
- OpenStreetMap (Leaflet.js) — accommodation map display

---

## Tech Stack

| Layer    | Technology                               |
| -------- | ---------------------------------------- |
| Backend  | PHP 8.2, Symfony 6.4, Doctrine ORM       |
| Frontend | Twig, Bootstrap 5, AdminLTE, jQuery      |
| Database | MySQL / MariaDB                          |
| Payments | Stripe PHP SDK                           |
| AI       | OpenAI API, Groq API                     |
| Maps     | OpenStreetMap + Leaflet.js               |
| Auth     | Symfony Security, Google/Facebook OAuth2 |
| Email    | Symfony Mailer                           |
| Testing  | PHPUnit 11, PHPStan 2.1                  |

---

## Modules & Contributors

| Module                         | Developer         |
| ------------------------------ | ----------------- |
| 🚌 Transport Management        | Siwar Khalfaoui   |
| 🧭 Guides & Tours Management   | Madeni Mariem     |
| 🗺️ Destination & Accommodation | Esseket Ahmed     |
| ⭐ Recommendations & Feedback  | Ben Kermich Ahmed |
| 👤 User Management             | Jmei Essia        |
| 📅 Reservation Management      | Nsiri Nour        |

---

## Getting Started

**Prerequisites:** PHP 8.2+, Composer, MySQL, Symfony CLI

```bash
git clone https://github.com/SiwarKhalfaoui/Esprit-PIDEV-3A59-VoyagePlatform.git
cd Esprit-PIDEV-3A59-VoyagePlatform

composer install

cp .env .env.local
# Edit .env.local with your credentials

php bin/console doctrine:database:create
php bin/console doctrine:migrations:migrate
php bin/console app:create-admin admin@trava.com --password Admin1234 --firstname Admin --lastname TRAVA

symfony server:start
```

**Required `.env.local` keys:**

```
DATABASE_URL=mysql://root:@127.0.0.1:3306/voyage_platform
STRIPE_SECRET_KEY=sk_test_...
STRIPE_PUBLISHABLE_KEY=pk_test_...
OPENWEATHER_API_KEY=...
GROQ_API_KEY=...
MAILER_DSN=smtp://...
```

---

## Running Tests

```bash
php bin/phpunit
php bin/phpunit tests/Service/TransportManagerTest.php
vendor/bin/phpstan analyse src/ --level=5
```

---

_Esprit School of Engineering · Tunisia · 2025–2026_
