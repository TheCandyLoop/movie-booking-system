## Run it locally (Docker)

```bash
docker compose up --build
```

- App: http://localhost:3000
- API: http://localhost:8080/api/movies

Demo movies and shows are seeded on first start.

## Run without Docker (dev mode)

```bash
# 1. Postgres + Redis only
docker compose up postgres redis -d      # postgres is not published by default; add "ports: ['5432:5432']" to it, same for redis 6379

# 2. Backend (Java 17, Maven)
cd backend && mvn spring-boot:run

# 3. Frontend (Node 20)
cd frontend && npm install && npm run dev   # http://localhost:5173, proxies /api to :8080
```

## How double booking is prevented

Three layers:

1. **Redis seat lock** (`SeatLockService`): `SET seatlock:{show}:{seat} {token} NX EX 300`.
   `NX` makes the claim atomic, so two customers can never both hold a seat. `EX` makes an abandoned hold disappear on its own after 5 minutes (`LOCK_TTL_SECONDS`).
   Locking several seats is all-or-nothing; if one fails, the others are rolled back.
2. **Ownership check on confirm**: a booking is only accepted if the caller's lock token still owns every seat. If the hold expired, the API returns `410 Gone`. Locks are released with a Lua script so you can only delete your own lock.
3. **Database unique constraint** on `(show_id, seat_label)` in `bookings`: even if Redis were flushed, Postgres refuses a second booking and the API returns `409`.

## API

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/movies` | List movies |
| GET | `/api/movies/{id}/shows` | Shows for a movie |
| GET | `/api/shows/{id}/seats` | Seat map: `AVAILABLE` / `LOCKED` / `BOOKED` |
| POST | `/api/shows/{id}/lock` | `{seats:["A1","A2"]}` → `{lockToken, expiresInSeconds}` (409 if taken) |
| POST | `/api/shows/{id}/unlock` | `{seats, lockToken}` release a hold |
| POST | `/api/shows/{id}/book` | `{seats, lockToken, email}` confirm booking (410 if hold expired) |
| GET | `/api/bookings?email=` | Booking history |

Quick test of the race condition:

```bash
curl -X POST localhost:8080/api/shows/1/lock -H 'Content-Type: application/json' -d '{"seats":["A1"]}'   # 200
curl -X POST localhost:8080/api/shows/1/lock -H 'Content-Type: application/json' -d '{"seats":["A1"]}'   # 409
```

## CI/CD

- `.github/workflows/ci.yml`: on pull requests: `mvn verify` (backend tests) and `npm run build` (frontend).
- `.github/workflows/deploy.yml`: on push to `main`: runs CI, builds Docker images, pushes them to **Amazon ECR**, then SSHes into an **EC2** host and runs `docker compose pull && up -d`.

### One-time AWS setup

1. **ECR**: create two repositories: `movie-booking-backend` and `movie-booking-frontend`.
2. **EC2**: launch an Amazon Linux 2023 / Ubuntu instance, install Docker + Docker Compose plugin + AWS CLI, open ports 22 and 80 in the security group.
3. Attach an **IAM role** to the instance with `AmazonEC2ContainerRegistryReadOnly` (so it can pull from ECR).
4. On the instance: `mkdir ~/movie-booking && echo "POSTGRES_PASSWORD=<strong-password>" > ~/movie-booking/.env`
5. In GitHub → Settings → Secrets and variables → Actions, add:

| Secret | Value |
|---|---|
| `AWS_ACCESS_KEY_ID` / `AWS_SECRET_ACCESS_KEY` | IAM user allowed to push to ECR |
| `AWS_REGION` | e.g. `ap-south-1` |
| `EC2_HOST` | Public IP / DNS of the instance |
| `EC2_USER` | `ec2-user` or `ubuntu` |
| `EC2_SSH_KEY` | Private key contents (PEM) |

Push to `main` and the site is live at `http://<EC2_HOST>`.

> For production, move Postgres to **RDS** and Redis to **ElastiCache** (set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `REDIS_HOST` on the backend) and put the site behind HTTPS (ALB + ACM).

## Project layout

```
backend/    Spring Boot 3 (Java 17): model, repo, service (SeatLockService, BookingService), web
frontend/   React 18 + Vite, served by nginx in Docker (nginx proxies /api to the backend)
docker-compose.yml       local stack
docker-compose.prod.yml  EC2 stack (pulls images from ECR)
.github/workflows/       ci.yml, deploy.yml
```
