-- ============================================================
--  VoyagePlatform — H2 Schema (100% Aligned with Java Code)
-- ============================================================

-- ── 1. USERS ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
                                     id         INT          AUTO_INCREMENT PRIMARY KEY,
                                     email      VARCHAR(150) NOT NULL,
    roles      VARCHAR(255) DEFAULT '["ROLE_USER"]',
    password   VARCHAR(255),
    nom        VARCHAR(100),
    prenom     VARCHAR(100),
    tel        VARCHAR(20),
    created_at DATETIME,
    updated_at DATETIME
    );

-- ── 2. TRIP (Voyage) ────────────────────────────────────────
CREATE TABLE IF NOT EXISTS trip (
                                    id           INT          AUTO_INCREMENT PRIMARY KEY,
                                    destination  VARCHAR(200),
    price        DOUBLE,
    devise_cible VARCHAR(10),
    start_date   DATETIME,
    end_date     DATETIME,
    description  TEXT,
    created_at   DATETIME,
    updated_at   DATETIME
    );

-- ── 3. DESTINATION ───────────────────────────────────────────
CREATE TABLE IF NOT EXISTS destination (
                                           id          INT          AUTO_INCREMENT PRIMARY KEY,
                                           name        VARCHAR(200),
    slug        VARCHAR(200),
    country     VARCHAR(100),
    description TEXT,
    image_name  VARCHAR(255),
    created_at  DATETIME,
    updated_at  DATETIME
    );

-- ── 4. GUIDE ─────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS guide (
                                     id         INT          AUTO_INCREMENT PRIMARY KEY,
                                     first_name VARCHAR(100),
    last_name  VARCHAR(100),
    full_name  VARCHAR(200) GENERATED ALWAYS AS (TRIM(CONCAT(COALESCE(first_name,''), ' ', COALESCE(last_name,'')))),
    email      VARCHAR(150),
    phone      VARCHAR(20),
    photo      VARCHAR(500),
    image_path VARCHAR(500) GENERATED ALWAYS AS (photo),
    password   VARCHAR(255),
    bio        TEXT,
    languages  VARCHAR(500),
    username   VARCHAR(150),
    created_at DATETIME
    );

-- ── 5. TOUR CATEGORY ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tour_category (
                                             id        INT          AUTO_INCREMENT PRIMARY KEY,
                                             name      VARCHAR(100),
    min_price DOUBLE DEFAULT 0,
    max_price DOUBLE DEFAULT 9999
    );

-- ── 6. TOUR ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tour (
                                    id           INT          AUTO_INCREMENT PRIMARY KEY,
                                    title        VARCHAR(200),
    description  TEXT,
    price        DOUBLE,
    duration     INT,
    location     VARCHAR(200),
    location_lat DOUBLE,
    location_lng DOUBLE,
    views        INT          DEFAULT 0,
    created_at   DATETIME,
    is_active    BOOLEAN      DEFAULT TRUE,
    image_path   VARCHAR(500),
    guide_id     INT,
    category_id  INT,
    FOREIGN KEY (guide_id)    REFERENCES guide(id)         ON DELETE SET NULL,
    FOREIGN KEY (category_id) REFERENCES tour_category(id) ON DELETE SET NULL
    );

-- ── 7. TOUR SCHEDULE ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tour_schedule (
                                             id                  INT         AUTO_INCREMENT PRIMARY KEY,
                                             tour_id             INT,
                                             guide_id            INT,
                                             schedule_date       DATE,
                                             start_time          TIME,
                                             end_time            TIME,
                                             max_participants    INT         DEFAULT 10,
                                             meeting_point       VARCHAR(300),
    status              VARCHAR(50) DEFAULT 'PENDING',
    guide_notes         TEXT,
    admin_notes         TEXT,
    proposed_date       DATE,
    proposed_start_time TIME,
    proposed_end_time   TIME,
    created_at          DATETIME,
    updated_at          DATETIME,
    FOREIGN KEY (tour_id)  REFERENCES tour(id)  ON DELETE CASCADE,
    FOREIGN KEY (guide_id) REFERENCES guide(id) ON DELETE SET NULL
    );

-- ── 8. TOUR PHOTO ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tour_photo (
                                          id         INT          AUTO_INCREMENT PRIMARY KEY,
                                          tour_id    INT,
                                          image_path VARCHAR(500),
    created_at DATETIME,
    FOREIGN KEY (tour_id) REFERENCES tour(id) ON DELETE CASCADE
    );

-- ── 9. TOUR VIEW ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS tour_view (
                                         id        INT AUTO_INCREMENT PRIMARY KEY,
                                         tour_id   INT,
                                         viewed_at DATETIME,
                                         FOREIGN KEY (tour_id) REFERENCES tour(id) ON DELETE CASCADE
    );

-- ── 10. GUIDE AVAILABILITY ───────────────────────────────────
CREATE TABLE IF NOT EXISTS guide_availability (
                                                  id           INT     AUTO_INCREMENT PRIMARY KEY,
                                                  guide_id     INT,
                                                  date         DATE,
                                                  start_time   TIME,
                                                  end_time     TIME,
                                                  max_people   INT     DEFAULT 1,
                                                  is_available BOOLEAN DEFAULT TRUE,
                                                  FOREIGN KEY (guide_id) REFERENCES guide(id) ON DELETE CASCADE
    );

-- ── 11. BOOKING TOUR ─────────────────────────────────────────
CREATE TABLE IF NOT EXISTS booking_tour (
                                            id               INT         AUTO_INCREMENT PRIMARY KEY,
                                            tour_id          INT,
                                            guide_id         INT,
                                            availability_id  INT,
                                            tour_title       VARCHAR(200),
    traveler_name    VARCHAR(200),
    traveler_email   VARCHAR(150),
    traveler_phone   VARCHAR(20),
    number_of_people INT         DEFAULT 1,
    total_price      DOUBLE,
    status           VARCHAR(50) DEFAULT 'pending',
    meeting_link     VARCHAR(500),
    meeting_uuid     VARCHAR(100),
    created_at       DATETIME,
    FOREIGN KEY (guide_id)        REFERENCES guide(id)              ON DELETE SET NULL,
    FOREIGN KEY (availability_id) REFERENCES guide_availability(id) ON DELETE SET NULL
    );

-- ── 12. TRANSPORT ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS transport (
                                         id               INT         AUTO_INCREMENT PRIMARY KEY,
                                         type             VARCHAR(50),
    company_name     VARCHAR(200),
    departure_city   VARCHAR(100),
    arrival_city     VARCHAR(100),
    price            DOUBLE,
    duration_minutes INT,
    available_seats  INT,
    description      TEXT,
    image_url        VARCHAR(500),
    image_name       VARCHAR(255),
    status           VARCHAR(20) DEFAULT 'actif',
    created_at       DATETIME,
    updated_at       DATETIME
    );

-- ── 13. TRANSPORT SCHEDULE ───────────────────────────────────
CREATE TABLE IF NOT EXISTS transport_schedule (
                                                  id              INT         AUTO_INCREMENT PRIMARY KEY,
                                                  transport_id    INT,
                                                  departure_time  DATETIME,
                                                  arrival_time    DATETIME,
                                                  available_seats INT,
                                                  status          VARCHAR(50) DEFAULT 'scheduled',
    created_at      DATETIME,
    updated_at      DATETIME,
    FOREIGN KEY (transport_id) REFERENCES transport(id) ON DELETE CASCADE
    );

-- ── 14. RESERVATION ──────────────────────────────────────────
CREATE TABLE IF NOT EXISTS reservation (
                                           id               INT         AUTO_INCREMENT PRIMARY KEY,
                                           trip_id          INT,
                                           date_reservation DATE,
                                           nb_persons       INT,
                                           total_price      DOUBLE,
                                           payment_method   VARCHAR(50),
    status           VARCHAR(50),
    user_id          INT,
    FOREIGN KEY (trip_id) REFERENCES trip(id)  ON DELETE SET NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL
    );

-- ── 15. RECOMMENDATION ───────────────────────────────────────
CREATE TABLE IF NOT EXISTS recommendation (
                                              id             INT    AUTO_INCREMENT PRIMARY KEY,
                                              destination_id INT,
                                              score          DOUBLE,
                                              reason         TEXT,
                                              created_at     DATETIME,
                                              FOREIGN KEY (destination_id) REFERENCES destination(id) ON DELETE CASCADE
    );

-- ── 16. RECOMMENDATION FEEDBACK ──────────────────────────────
CREATE TABLE IF NOT EXISTS recommendation_feedback (
                                                       id                INT         AUTO_INCREMENT PRIMARY KEY,
                                                       liked             BOOLEAN,
                                                       comment           TEXT,
                                                       approved          BOOLEAN,
                                                       moderation_reason VARCHAR(255),
    created_at        DATETIME,
    recommendation_id INT,
    user_id           INT,
    FOREIGN KEY (recommendation_id) REFERENCES recommendation(id) ON DELETE CASCADE,
    FOREIGN KEY (user_id)           REFERENCES users(id)          ON DELETE SET NULL
    );

-- ── 17. ADMIN NOTIFICATION ───────────────────────────────────
CREATE TABLE IF NOT EXISTS admin_notification (
                                                  id         INT         AUTO_INCREMENT PRIMARY KEY,
                                                  message    TEXT,
                                                  type       VARCHAR(50),
    is_read    BOOLEAN     DEFAULT FALSE,
    created_at DATETIME
    );

-- ── ACCOMMODATION ────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS accommodation (
                                             id             INT         AUTO_INCREMENT PRIMARY KEY,
                                             name           VARCHAR(200),
    slug           VARCHAR(200),
    type           VARCHAR(100),
    description    TEXT,
    price          DOUBLE,
    address        VARCHAR(300),
    city           VARCHAR(100),
    image_name     VARCHAR(500),
    latitude       DOUBLE,
    longitude      DOUBLE,
    destination_id INT,
    status         VARCHAR(20) DEFAULT 'active',
    created_at     DATETIME,
    updated_at     DATETIME,
    FOREIGN KEY (destination_id) REFERENCES destination(id) ON DELETE SET NULL
    );

-- ── ROOM ─────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS room (
                                    id               INT         AUTO_INCREMENT PRIMARY KEY,
                                    accommodation_id INT,
                                    room_number      VARCHAR(50),
    room_type        VARCHAR(100),
    price            DOUBLE,
    capacity         INT,
    amenities        TEXT,
    image_url        VARCHAR(500),
    is_available     BOOLEAN     DEFAULT TRUE,
    status           VARCHAR(20) DEFAULT 'available',
    created_at       DATETIME,
    FOREIGN KEY (accommodation_id) REFERENCES accommodation(id) ON DELETE CASCADE
    );

-- ── VOUCHER CODE ─────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS voucher_code (
                                            id          INT         AUTO_INCREMENT PRIMARY KEY,
                                            code        VARCHAR(50) NOT NULL UNIQUE,
    value       DOUBLE,
    is_active   BOOLEAN     DEFAULT TRUE,
    expiry_date DATE,
    created_at  DATETIME
    );

-- ── AMENITY ──────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS amenity (
                                       id         INT          AUTO_INCREMENT PRIMARY KEY,
                                       name       VARCHAR(100) NOT NULL,
    icon       VARCHAR(100),
    created_at DATETIME
    );

-- ── ACCOMMODATION_AMENITY ────────────────────────────────────
CREATE TABLE IF NOT EXISTS accommodation_amenity (
                                                     accommodation_id INT,
                                                     amenity_id       INT,
                                                     PRIMARY KEY (accommodation_id, amenity_id),
    FOREIGN KEY (accommodation_id) REFERENCES accommodation(id) ON DELETE CASCADE,
    FOREIGN KEY (amenity_id)       REFERENCES amenity(id)       ON DELETE CASCADE
    );

-- ── ACCOMMODATION RESERVATION ────────────────────────────────
CREATE TABLE IF NOT EXISTS accommodation_reservation (
                                                         id               INT         AUTO_INCREMENT PRIMARY KEY,
                                                         reservation_code VARCHAR(50),
    accommodation_id INT,
    room_id          INT,
    user_id          INT,
    user_name        VARCHAR(200),
    user_email       VARCHAR(150),
    check_in         DATE,
    check_out        DATE,
    check_in_date    DATE,
    check_out_date   DATE,
    total_price      DOUBLE,
    final_price      DOUBLE,
    status           VARCHAR(50) DEFAULT 'pending',
    payment_method   VARCHAR(50),
    voucher_code_id  INT,
    number_of_guests INT         DEFAULT 1,
    guest_phone      VARCHAR(20),
    special_requests TEXT,
    created_at       DATETIME,
    updated_at       DATETIME,
    FOREIGN KEY (accommodation_id) REFERENCES accommodation(id) ON DELETE SET NULL,
    FOREIGN KEY (user_id)          REFERENCES users(id)         ON DELETE SET NULL
    );

-- ============================================================
--  SEED DATA
-- ============================================================

-- USERS
INSERT INTO users (email, roles, password, nom, prenom, tel, created_at) VALUES
                                                                             ('admin@voyage.tn', '["ROLE_ADMIN"]', 'admin123', 'Admin', 'System', '00000000', NOW()),
                                                                             ('client@test.tn',  '["ROLE_USER"]',  '123456',   'Mohamed', 'Ben Ali',   '55512345', NOW()),
                                                                             ('sarra@email.tn',  '["ROLE_USER"]',  '123456',   'Sarra',   'Trabelsi',  '55678901', NOW());

-- TRIPS
INSERT INTO trip (destination, price, devise_cible, start_date, end_date, description, created_at) VALUES
                                                                                                       ('Djerba, Tunisie',  450.00,  'TND', '2025-08-10 08:00:00', '2025-08-15 18:00:00', 'Découvrez les plages paradisiaques de Djerba.', NOW()),
                                                                                                       ('Istanbul, Turquie',1200.00, 'EUR', '2025-09-05 10:00:00', '2025-09-12 22:00:00', 'Voyage culturel avec visite de la Mosquée Bleue.', NOW()),
                                                                                                       ('Paris, France',     980.00, 'EUR', '2025-07-20 07:00:00', '2025-07-27 20:00:00', 'Séjour romantique à Paris incluant la Tour Eiffel.', NOW()),
                                                                                                       ('Dubai, Emirates',  1500.00, 'USD', '2025-11-01 09:00:00', '2025-11-08 21:00:00', 'Luxe et détente au cœur du désert.', NOW()),
                                                                                                       ('Maldives',         1800.00, 'USD', '2025-12-15 06:00:00', '2025-12-22 18:00:00', 'Séjour all-inclusive dans un resort sur l''eau.', NOW());

-- RESERVATIONS
INSERT INTO reservation (trip_id, date_reservation, nb_persons, total_price, payment_method, status, user_id) VALUES
                                                                                                                  (1, '2025-06-01', 2, 900.00,  'Carte Bancaire', 'confirmed', 2),
                                                                                                                  (2, '2025-06-10', 1, 1200.00, 'PayPal',         'pending',   3),
                                                                                                                  (3, '2025-06-15', 3, 2940.00, 'Carte Bancaire', 'confirmed', 2);

-- TRANSPORTS
INSERT INTO transport (type, company_name, departure_city, arrival_city, price, duration_minutes, available_seats, description, status, created_at) VALUES
                                                                                                                                                        ('Vol',   'Tunisair',       'Tunis', 'Djerba',   180.00,  55, 42,  'Vol direct vers Djerba.',          'actif', NOW()),
                                                                                                                                                        ('Vol',   'Turkish Airlines','Tunis','Istanbul',  450.00, 150, 15,  'Vol avec escale.',                 'actif', NOW()),
                                                                                                                                                        ('Bus',   'SNTRI',          'Tunis', 'Sousse',    35.00,  120, 50,  'Trajet direct en bus climatisé.',  'actif', NOW()),
                                                                                                                                                        ('Train', 'SNCFT',          'Tunis', 'Sfax',      45.00,  200, 100, 'Train régional confortable.',      'actif', NOW());

-- DESTINATIONS
INSERT INTO destination (name, slug, country, description, image_name, created_at) VALUES
                                                                                       ('Hammamet', 'hammamet', 'Tunisie', 'Station balnéaire célèbre.',          'hamamet.jpg', NOW()),
                                                                                       ('Sousse',   'sousse',   'Tunisie', 'Ville historique avec médina.',        'sousse.jpg',  NOW()),
                                                                                       ('Tabarka',  'tabarka',  'Tunisie', 'Destination idéale pour la plongée.', 'tabarka.jpg', NOW()),
                                                                                       ('Tozeur',   'tozeur',   'Tunisie', 'Porte du désert et oasis.',           'tozeur.jpg',  NOW());

-- GUIDES
INSERT INTO guide (first_name, last_name, email, phone, photo, password) VALUES
                                                                             ('Ahmed',   'Haddad',    'ahmed.guide@voyage.tn',    '22000111', 'guide1.jpg', 'guide123'),
                                                                             ('Leila',   'Marsouri',  'leila.guide@voyage.tn',    '22000222', 'guide2.jpg', 'guide123'),
                                                                             ('Youssef', 'Ben Salem', 'siouarkhalfaoui@gmail.com','22000333', 'guide3.jpg', 'guide123');

-- TOUR CATEGORIES
INSERT INTO tour_category (name, min_price, max_price) VALUES
                                                           ('Aventure', 200,  800),
                                                           ('Culture',  100,  600),
                                                           ('Luxueux',  1000, 5000);

-- TOURS
INSERT INTO tour (title, description, price, duration, location, views, is_active, guide_id, category_id, created_at) VALUES
                                                                                                                          ('Safari au Désert',  'Excursion en 4x4 dans les dunes.', 350.00, 2, 'Douz',   120, TRUE, 1, 1, NOW()),
                                                                                                                          ('Tour de la Médina', 'Visite guidée historique.',          80.00, 1, 'Sousse',  85, TRUE, 2, 2, NOW());

-- RECOMMENDATIONS
INSERT INTO recommendation (destination_id, score, reason, created_at) VALUES
                                                                           (1, 9.5, 'Plages paradisiaques, artisanat local, parfait pour les familles en été.', NOW()),
                                                                           (2, 8.8, 'Capitale mondiale de la plongée sous-marine.',                              NOW()),
                                                                           (3, 9.0, 'Ville authentique avec des paysages époustouflants.',                       NOW()),
                                                                           (4, 8.5, 'Ville authentique avec médina classée UNESCO.',                             NOW());

-- RECOMMENDATION FEEDBACKS
INSERT INTO recommendation_feedback (liked, comment, approved, moderation_reason, created_at, recommendation_id, user_id) VALUES
                                                                                                                              (TRUE,  'Excellent voyage, je recommande vivement !', TRUE, NULL,       NOW(), 1, 2),
                                                                                                                              (FALSE, 'Un peu cher par rapport à la qualité.',      TRUE, 'Pertinent',NOW(), 2, 3);

-- ACCOMMODATIONS
INSERT INTO accommodation (name, slug, type, address, price, image_name, latitude, longitude, destination_id, status, created_at, updated_at) VALUES
                                                                                                                                                  ('Royal Hammamet Resort','royal-hammamet-resort','Resort',    'Route de la Plage, Hammamet',   150.00,'royal_hammamet.jpg',36.4000,10.6166,1,'active',NOW(),NOW()),
                                                                                                                                                  ('Sousse AirBnb',        'sousse-airbnb',        'Apartment', 'Avenue Habib Bourguiba, Sousse', 85.00,'sousse_airbnb.jpg', 35.8255,10.6369,2,'active',NOW(),NOW()),
                                                                                                                                                  ('Tozeur Star Hotel',    'tozeur-star-hotel',     'Hotel',     'Avenue Habib Bourguiba, Tozeur',120.00,'tozeur_star.jpg',   33.9197, 8.1336,4,'active',NOW(),NOW());

-- ROOMS
INSERT INTO room (accommodation_id, room_number, room_type, price, capacity, amenities, image_url, is_available, status, created_at) VALUES
                                                                                                                                         (1,'101','Double Room',150.00,2,'WiFi, TV, Mini-Bar',          'room101.jpg',  TRUE, 'available',   NOW()),
                                                                                                                                         (1,'102','Suite',      250.00,4,'WiFi, TV, Sea View, Mini-Bar','suite102.jpg', TRUE, 'available',   NOW()),
                                                                                                                                         (2,'201','Apartment',   85.00,3,'WiFi, Kitchen, AC',           'apt201.jpg',   TRUE, 'available',   NOW()),
                                                                                                                                         (3,'301','Single Room',120.00,1,'WiFi, TV',                    'single301.jpg',TRUE, 'available',   NOW()),
                                                                                                                                         (3,'302','Double Room',120.00,2,'WiFi, TV',                    'double302.jpg',FALSE,'maintenance', NOW());

-- VOUCHERS
MERGE INTO voucher_code (code, value, is_active, expiry_date, created_at) KEY(code) VALUES
    ('SUMMER25',  15.00, TRUE,  '2025-12-31', NOW()),
    ('WELCOME10', 10.00, TRUE,  NULL,          NOW()),
    ('EXPIRED20', 20.00, FALSE, '2024-01-01', NOW());

-- AMENITIES
INSERT INTO amenity (name, icon, created_at) VALUES
                                                 ('WiFi',             'wifi',        NOW()),
                                                 ('Parking',          'parking',     NOW()),
                                                 ('Pool',             'pool',        NOW()),
                                                 ('Air Conditioning', 'ac',          NOW()),
                                                 ('Restaurant',       'restaurant',  NOW()),
                                                 ('Spa',              'spa',         NOW());

-- ════════════════════════════════════════════════════════════════
--  PROFESSIONAL TEST DATA
-- ════════════════════════════════════════════════════════════════

-- MORE RECOMMENDATIONS
INSERT INTO recommendation (destination_id, score, reason, created_at) VALUES
                                                                           (1, 9.5, 'Plages paradisiaques, artisanat local, parfait pour les familles en été. Excursions en bateau disponibles.', NOW()),
                                                                           (2, 8.8, 'Destination historique avec médina classée UNESCO. Excellente pour la culture et la photographie.',           NOW()),
                                                                           (3, 9.0, 'Capitale mondiale de la plongée sous-marine. Découvrez des coraux majestueux.',                              NOW()),
                                                                           (4, 8.5, 'Ville authentique avec des paysages époustouflants et des grottes. Ambiance paisible et sécurisée.',         NOW());

-- MORE TOURS
INSERT INTO tour (title, description, price, duration, location, views, is_active, image_path, guide_id, category_id, created_at) VALUES
                                                                                                                                      ('Sahara Sunset Trek',      'Traversée de 3 jours dans les dunes dorées avec nuits sous les étoiles.',              450.00, 3,'Douz, Tunisie',          230,TRUE,'sahara_sunset.jpg',   1,1,NOW()),
                                                                                                                                      ('Medina Walking Tour',     'Découvrez les secrets de la médina de Sousse avec un guide local certifié.',            60.00, 1,'Sousse, Tunisie',        410,TRUE,'medina_walk.jpg',     2,2,NOW()),
                                                                                                                                      ('Historical Tunis Tour',   'Circuit de 5 jours couvrant Carthage, Kairouan, Sfax et Tozeur.',                    1200.00, 5,'Multiple villes',         580,TRUE,'historical_tunis.jpg',1,1,NOW()),
                                                                                                                                      ('Kerkennah Island Escape', 'Weekend détente sur les îles Kerkennah. Bateau, plage et gastronomie.',                180.00, 2,'Kerkennah, Tunisie',      95,TRUE,'kerkennah.jpg',       3,1,NOW()),
                                                                                                                                      ('Sidi Bou Said Discovery', 'Balade dans le village bleu et blanc au nord de Tunis. Art et panorama.',               90.00, 1,'Sidi Bou Said, Tunisie', 320,TRUE,'sidibousaid.jpg',     3,2,NOW());

-- TOUR SCHEDULES (fixed columns to match new schema)
INSERT INTO tour_schedule (tour_id, guide_id, schedule_date, start_time, end_time, max_participants, status, created_at, updated_at) VALUES
                                                                                                                                         (1, 1, '2025-08-15', '08:00:00', '18:00:00', 12, 'PENDING', NOW(), NOW()),
                                                                                                                                         (1, 1, '2025-09-01', '08:00:00', '18:00:00', 10, 'PENDING', NOW(), NOW()),
                                                                                                                                         (2, 2, '2025-08-20', '09:00:00', '17:00:00', 15, 'PENDING', NOW(), NOW());

-- TOUR VIEWS
INSERT INTO tour_view (tour_id, viewed_at) VALUES
                                               (1,'2025-06-01 14:23:00'),(1,'2025-06-02 09:15:00'),(1,'2025-06-04 16:40:00'),
                                               (1,'2025-06-10 11:05:00'),(2,'2025-06-05 10:00:00'),(2,'2025-06-06 14:30:00'),
                                               (3,'2025-06-07 08:45:00'),(3,'2025-06-08 15:20:00'),(4,'2025-06-09 10:10:00'),
                                               (6,'2025-06-11 12:00:00'),(6,'2025-06-12 09:30:00'),(7,'2025-06-13 14:00:00'),
                                               (7,'2025-06-14 10:45:00');

-- ════════════════════════════════════════════════════════════════
--  TEST GUIDE DATA (Youssef Ben Salem — ID 3)
-- ════════════════════════════════════════════════════════════════

-- Guide availability slots
INSERT INTO guide_availability (guide_id, date, start_time, end_time, max_people, is_available) VALUES
                                                                                                    (3,'2025-08-20','08:00:00','18:00:00',10,TRUE),
                                                                                                    (3,'2025-08-21','08:00:00','18:00:00',10,TRUE),
                                                                                                    (3,'2025-08-22','08:00:00','18:00:00',10,TRUE),
                                                                                                    (3,'2025-08-25','07:00:00','19:00:00', 8,TRUE),
                                                                                                    (3,'2025-08-26','07:00:00','19:00:00', 8,TRUE),
                                                                                                    (3,'2025-09-01','09:00:00','17:00:00',12,TRUE),
                                                                                                    (3,'2025-09-05','09:00:00','17:00:00',12,TRUE),
                                                                                                    (3,'2025-09-10','08:00:00','18:00:00',15,TRUE),
                                                                                                    (3,'2025-09-15','08:00:00','18:00:00',15,TRUE);

-- Sample bookings for the test guide
INSERT INTO booking_tour (tour_id, guide_id, availability_id, tour_title, traveler_name, traveler_email, traveler_phone, number_of_people, total_price, status, created_at) VALUES
                                                                                                                                                                                (6,3,NULL,'Kerkennah Island Escape','Fatma Khelifi', 'fatma@email.tn', '55400111',2,360.00,'confirmed',NOW()),
                                                                                                                                                                                (7,3,NULL,'Sidi Bou Said Discovery','Omar Jebali',   'omar@email.tn',  '55400222',4,360.00,'confirmed',NOW()),
                                                                                                                                                                                (6,3,NULL,'Kerkennah Island Escape','Nour Chalbi',   'nour@email.tn',  '55400333',1,180.00,'pending',  NOW()),
                                                                                                                                                                                (7,3,NULL,'Sidi Bou Said Discovery','Karim Bouazizi','karim@email.tn', '55400444',3,270.00,'pending',  NOW());