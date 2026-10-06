# Tiger Sports Padel — Production Backend & Database

Production backend API and database system for **Tiger Sports Padel Club** (Malawi), serving both the **Client Mobile App** (iOS & Android) and the **Admin Mobile / Web App**.

---

## 🎾 System Overview

- **Operating Hours:** Open 24 Hours / 7 Days a week (day and night reservations).
- **Courts:** 3 competition courts (2 Covered with architectural canopies, 1 Open Sky).
- **Currency:** Malawi Kwacha (MWK).
- **Brand Colors:** Primary `#E2262B` (Tiger Red), Secondary `#141414` (Dark Black) & White.
- **Interactive Documentation:** Available at `http://localhost:3000/docs` and `/api/docs`.

---

## 📋 Business Rules & Logic

### 1. Duration Rules
- **Minimum duration:** 1 hour (`1.0h`). 30-minute-only bookings are strictly rejected.
- **1 hour 30 minutes (`1.5h`) allowed.**
- **Maximum duration:** 10 hours (`10.0h`).
- **Interval steps:** 30-minute steps only for lengths above 1 hour (`1.0h`, `1.5h`, `2.0h`, `2.5h`, `3.0h`, ... `10.0h`).

### 2. Day Types & 17:00 Split Pricing
- **Day Types:**
  - `WEEKDAY`: Monday – Friday
  - `WEEKEND`: Saturday & Public Holidays
  - `SUNDAY_FAMILY`: Sunday
- **Time Slots:**
  - `DAY`: Before 17:00 (e.g. 06:00 to 16:59).
  - `EVENING`: 17:00 and after (including overnight play, e.g. 22:00, 01:00).
- **17:00 Crossing Rule:** A reservation spanning 17:00 is calculated per half-hour segment at each segment's own Day/Evening rate, then summed.

### 3. Rate Card (MWK per hour)

| Court Type | Day Type | Day (before 17:00) | Evening (17:00+ & Overnight) |
|---|---|---|---|
| **COVERED (Courts 1 & 2)** | Weekday (Mon–Fri) | **50,000 MWK** | **80,000 MWK** |
| **COVERED (Courts 1 & 2)** | Weekend (Sat / Hol) | **70,000 MWK** | **80,000 MWK** |
| **COVERED (Courts 1 & 2)** | Sunday Family (Sun) | **40,000 MWK** | **50,000 MWK** |
| **OPEN (Court 3)** | Weekday (Mon–Fri) | **40,000 MWK** | **80,000 MWK** |
| **OPEN (Court 3)** | Weekend (Sat / Hol) | **60,000 MWK** | **80,000 MWK** |
| **OPEN (Court 3)** | Sunday Family (Sun) | **30,000 MWK** | **40,000 MWK** |

### 4. Add-ons (Once per booking)
- **Padel Rackets Rental:** `+5,000 MWK` (Waived for Club & Elite Pro members).
- **Wilson Pro Padel 3-Ball Can:** `+50,000 MWK` (Waived for Elite Pro members).

### 5. Membership Tiers
1. **Guest Player:** Standard court rates, standard equipment rates, 3-day booking window.
2. **Play Member** (`35,000 MWK/mo`): 10% court discount, 7-day advance booking.
3. **Club Member** (`75,000 MWK/mo`): 15% court discount, free racket rentals, 1 free monthly hour, member events, 10-day advance booking.
4. **Elite Pro Member** (`140,000 MWK/mo`): 20% court discount, free rackets + free Wilson balls, 2 free monthly hours, priority 14-day booking, VIP events.

### 6. Prepaid Packages (90-Day Validity)
- `starter-5`: 5 hours for `190,000 MWK` (Save 10%)
- `club-10`: 10 hours for `360,000 MWK` (Save 15%)
- `pro-20`: 20 hours for `680,000 MWK` (Save 20%)
- `vip-30`: 30 hours for `950,000 MWK` (Save 25%)
- *Consumption rule:* 1 session = 1 hour; 1.5h uses 1.5 sessions. Deducts on booking, restores on cancellation.

### 7. Anti-Double-Booking & Expiration
- Guaranteed no overlapping reservations on the same court.
- `PENDING_VERIFICATION` mobile money bookings auto-expire after 30 minutes (configurable via `pending_timeout_minutes`) and automatically release the reserved slot.

---

## 🗄️ Database Schemas

- **PostgreSQL:** Complete schema in [`schema-postgres.sql`](schema-postgres.sql) (compatible with AWS RDS, Supabase, GCP Cloud SQL, Neon).
- **MySQL:** Complete schema in [`schema-mysql.sql`](schema-mysql.sql) (compatible with MySQL 8.0+ / MariaDB).
- **SQLite / Embedded:** Pre-configured in `src/database.js` (`data/tiger_sport.db`) for zero-configuration local deployment.

---

## 🚀 Running the Server

```bash
# 1. Install dependencies
npm install

# 2. Run automated tests
npm test

# 3. Start production server
npm start
# Server listens on port 3000 (proxied via Nginx / Cloud Run)
```

---

## 📡 API Reference Summary

### Public / Customer Endpoints
- `POST /api/auth/register` — Register player account (`fullName`, `phone`, `email`, `password`)
- `POST /api/auth/login` — Player login
- `GET /api/customer/me` — Profile, active membership tier, and package hours balance
- `GET /api/courts` — List all courts
- `GET /api/availability?date=YYYY-MM-DD[&court_id=...]` — 24/7 visual slot matrix
- `POST /api/pricing/calculate` — Price breakdown with 17:00 split & active membership discount
- `POST /api/bookings` — Create court reservation (validates duration, prevents conflicts)
- `POST /api/bookings/:id/proof` — Upload Airtel Money / TNM Mpamba payment screenshot
- `GET /api/bookings/my?phone=...` — Booking history and statuses
- `GET /api/packages` — List prepaid packages
- `POST /api/packages/purchase` — Buy package tier
- `GET /api/memberships` — List membership tiers & benefits
- `POST /api/memberships/subscribe` — Subscribe or renew membership
- `GET /api/events` — List tournaments and clinics
- `POST /api/events/:id/register` — RSVP / register for event

### Admin / Staff Endpoints (Bearer Token Required)
- `POST /api/admin/auth/login` — Staff login (Default: `admin` / `tigeradmin2026!`)
- `GET /api/admin/stats?date=YYYY-MM-DD` — Real-time revenue, bookings count, pending verification count
- `GET /api/admin/bookings` — List bookings with search & status filters
- `POST /api/admin/bookings/:id/verify` — Approve mobile money payment proof (marks `PAID`)
- `POST /api/admin/bookings/:id/reject` — Reject payment proof with reason (releases slot)
- `POST /api/admin/bookings/:id/mark-paid` — Record payment at venue counter
- `POST /api/admin/bookings/:id/cancel` — Cancel booking & restore package hours
- `POST /api/admin/bookings/walk-in` — Create staff phone / walk-in reservation
- `GET /api/admin/schedule?date=YYYY-MM-DD` — 24/7 court schedule
- `GET /api/admin/packages/summary` — Active packages, hours liability, and purchases
- `GET /api/admin/memberships/summary` — Active members by tier & revenue
- `GET /api/admin/rates` — Read editable rate card
- `PUT /api/admin/rates` — Update hourly rates
- `GET /api/admin/export/csv?date=YYYY-MM-DD` — **Export TSOMS Financial CSV** with columns:
  `Date,Customer,Phone,Hours,Court,Court Type,Day Type,Time Slot,Add-ons,Total Net,Paid Online,Pay At Venue,Status,Payment Proof,Ref,Package Hours`
