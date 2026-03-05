# VoyagePlatform – Intelligent Travel Assistant

## Overview

This project was developed as part of the PIDEV – 3rd Year Engineering Program at **Esprit School of Engineering** (Academic Year 2025–2026).

VoyagePlatform is a full-stack intelligent travel assistant web application that allows users to search, book, and manage travel services including transport, accommodations, destinations, tours, and more — all in one platform.

## Features

- 🚌 **Transport Management** — Search and book planes, trains, buses, ferries, and car rentals with advanced filters and scheduling
- 🏨 **Accommodation Management** — Browse and reserve hotels and lodging options
- 🗺️ **Destination Management** — Explore travel destinations with detailed information
- 🧭 **Guides & Tours Management** — Discover guided tours and experiences
- ⭐ **Recommendations** — Personalized travel recommendations powered by AI
- 👤 **User Management** — Secure authentication, profiles, and role-based access
- 📅 **Reservation Management** — End-to-end booking and reservation tracking
- 📊 **Admin Dashboard** — Full back-office management for all modules
- 📤 **Export** — Export data to CSV and PDF formats
- 🔐 **Security** — CSRF protection, input validation, and secure password hashing

## Tech Stack

### Frontend

- Twig (Symfony templating engine)
- Symfony UX Turbo
- Symfony UX Twig Components
- Symfony Asset Mapper
- Symfony Stimulus Bundle

### Backend

- PHP 8.1+
- Symfony 6.4
- Doctrine ORM 3.6
- Doctrine Migrations
- Doctrine Extensions (Stof)
- KnpPaginatorBundle (pagination)
- VichUploaderBundle (file uploads)
- TCPDF (PDF export)
- Symfony Mailer
- Symfony Security

### Authentication & OAuth

- Google OAuth2
- Facebook OAuth2
- KnpU OAuth2 Client Bundle

### AI & External APIs

- OpenAI PHP Client
- Groq AI API
- Guzzle HTTP Client

### Payments

- Stripe PHP SDK

### Database

- MySQL / MariaDB

### Testing & Quality

- PHPUnit 11
- PHPStan 2.1 (static analysis, level 5)
- Doctrine Doctor (ORM analysis)
- Symfony Web Profiler

## Architecture

The application follows the **MVC architecture** provided by Symfony, organized into modules:

```
src/
├── Controller/
│   ├── BackOffice/        # Admin controllers (one per module)
│   └── FrontOffice/       # Public-facing controllers
├── Entity/                # Doctrine ORM entities
├── Repository/            # Database query logic
├── Service/               # Business logic services
├── Form/                  # Symfony form types
└── DataFixtures/          # Test data
```

Each student is responsible for a dedicated module with its own entities, controllers, services, and tests.

## Contributors

| Name              | Module                    | GitHub Branch                  |
| ----------------- | ------------------------- | ------------------------------ |
| Siwar Khalfaoui   | Transport Management      | `feature/transport-validation` |
| Madeni Mariem     | Guides & Tours Management | —                              |
| Esseket Ahmed     | Destination Management    | —                              |
| Ben Kermich Ahmed | Recommendation Management | —                              |
| Jmei Essia        | User Management           | —                              |
| Nsiri Nour        | Reservation Management    | —                              |

## Academic Context

Developed at **Esprit School of Engineering – Tunisia**

- Program: PIDEV – 3rd Year Engineering
- Class: 3A59
- Academic Year: 2025–2026
- Institution: **Esprit School of Engineering**

## Getting Started

### Prerequisites

- PHP 8.1+
- Composer
- MySQL / MariaDB
- Symfony CLI

### Installation

```bash
# Clone the repository
git clone https://github.com/SiwarKhalfaoui/piReadySymfony.git
cd piReadySymfony

# Install PHP dependencies
composer install

# Configure environment
cp .env .env.local
# Edit .env.local with your database credentials

# Create database and run migrations
php bin/console doctrine:database:create
php bin/console doctrine:migrations:migrate

# Start the development server
symfony server:start
```

### Running Tests

```bash
# Run all unit tests
php bin/phpunit

# Run transport module tests only
php bin/phpunit tests/Service/TransportManagerTest.php

# Run static analysis
vendor/bin/phpstan analyse src/ --level=5
```

## Acknowledgments

- **Esprit School of Engineering** — for providing the academic framework and guidance
- Symfony Framework — https://symfony.com
- Doctrine ORM — https://www.doctrine-project.org
- GitHub Education — for supporting academic open-source projects
