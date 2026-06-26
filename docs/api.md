# CoWorkly API

Base URL local:

```text
http://localhost:8080
```

Swagger UI:

```text
http://localhost:8080/swagger-ui.html
```

OpenAPI JSON:

```text
http://localhost:8080/v3/api-docs
```

## Auth

Admin local seed, jika backend dijalankan lewat Docker Compose:

```text
email: admin@example.com
password: password123
```

Login:

```powershell
curl -Method POST http://localhost:8080/api/v1/auth/login `
  -ContentType "application/json" `
  -Body '{"email":"admin@example.com","password":"password123"}'
```

Gunakan token dari `accessToken` sebagai Bearer token:

```text
Authorization: Bearer <accessToken>
```

## Main Endpoints

Auth:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
GET  /api/v1/auth/me
```

Spaces:

```text
GET    /api/v1/spaces
GET    /api/v1/spaces/{id}
POST   /api/v1/admin/spaces
PUT    /api/v1/admin/spaces/{id}
DELETE /api/v1/admin/spaces/{id}
```

Availability:

```text
GET    /api/v1/spaces/{spaceId}/availability?date=YYYY-MM-DD
POST   /api/v1/admin/spaces/{spaceId}/availability-rules
GET    /api/v1/admin/spaces/{spaceId}/availability-rules
GET    /api/v1/staff/spaces/{spaceId}/availability-rules
PUT    /api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}
DELETE /api/v1/admin/spaces/{spaceId}/availability-rules/{ruleId}
POST   /api/v1/staff/spaces/{spaceId}/blocked-slots
GET    /api/v1/staff/spaces/{spaceId}/blocked-slots?date=YYYY-MM-DD
DELETE /api/v1/staff/spaces/{spaceId}/blocked-slots/{blockedSlotId}
```

Bookings:

```text
POST /api/v1/bookings
GET  /api/v1/bookings/my
GET  /api/v1/bookings/{id}
POST /api/v1/bookings/{id}/cancel
GET  /api/v1/staff/bookings
GET  /api/v1/staff/bookings/today
GET  /api/v1/staff/bookings/{id}
POST /api/v1/staff/bookings/{id}/confirm
POST /api/v1/staff/bookings/{id}/complete
POST /api/v1/staff/bookings/{id}/no-show
```

Payments:

```text
GET  /api/v1/payments/my
GET  /api/v1/bookings/{bookingId}/payment
POST /api/v1/payments/{paymentId}/simulate-success
POST /api/v1/payments/{paymentId}/simulate-failed
GET  /api/v1/staff/payments/today
```

## Pagination

Paginated endpoints return a stable frontend shape:

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0,
  "first": true,
  "last": true
}
```

## Error Format

Errors use the same shape across the API:

```json
{
  "timestamp": "2026-06-17T00:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "path": "/api/v1/bookings"
}
```

## Local Verification

Start local services:

```powershell
docker compose up --build
```

Run smoke test:

```powershell
.\scripts\local-smoke-test.ps1
```

Run customer booking smoke test:

```powershell
.\scripts\customer-smoke-test.ps1
```

## Frontend Local Flow

Start the frontend:

```powershell
cd D:\projectidan\spacebook\frontend
npm.cmd run dev
```

Open:

```text
http://localhost:5173
```

Customer pages:

```text
/register
/customer/login
/spaces
/customer/bookings
/customer/payments
/customer/profile
```

Staff/admin login remains:

```text
/login
```
