param(
  [string]$BaseUrl = "http://localhost:8080",
  [string]$AdminEmail = "admin@example.com",
  [string]$AdminPassword = "password123"
)

$ErrorActionPreference = "Stop"

function Invoke-Json {
  param(
    [string]$Method,
    [string]$Uri,
    [object]$Body = $null,
    [string]$Token = $null
  )

  $headers = @{}
  if ($Token) {
    $headers["Authorization"] = "Bearer $Token"
  }

  if ($null -eq $Body) {
    return Invoke-RestMethod -Method $Method -Uri $Uri -Headers $headers
  }

  $json = $Body | ConvertTo-Json -Depth 10
  return Invoke-RestMethod -Method $Method -Uri $Uri -Headers $headers -ContentType "application/json" -Body $json
}

function Assert-True {
  param(
    [bool]$Condition,
    [string]$Message
  )

  if (-not $Condition) {
    throw $Message
  }
}

$runId = [guid]::NewGuid().ToString("N").Substring(0, 8)
$bookingDate = (Get-Date).Date.AddDays(1)
$dayOfWeek = (($bookingDate.DayOfWeek.value__ + 6) % 7) + 1
$startAt = $bookingDate.AddHours(10).ToString("yyyy-MM-ddTHH:mm:ss")
$endAt = $bookingDate.AddHours(11).ToString("yyyy-MM-ddTHH:mm:ss")
$dateParam = $bookingDate.ToString("yyyy-MM-dd")

Write-Host "Checking health..."
$health = Invoke-Json -Method "GET" -Uri "$BaseUrl/actuator/health"
Assert-True ($health.status -eq "UP") "Expected health status UP"
Write-Host "Swagger UI: $BaseUrl/swagger-ui.html"

Write-Host "Logging in as seeded admin..."
$adminLogin = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/auth/login" -Body @{
  email = $AdminEmail
  password = $AdminPassword
}
$adminToken = $adminLogin.accessToken
Assert-True (-not [string]::IsNullOrWhiteSpace($adminToken)) "Admin login did not return access token"

Write-Host "Creating active space..."
$space = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/admin/spaces" -Token $adminToken -Body @{
  name = "Smoke Room $runId"
  type = "MEETING_ROOM"
  description = "Created by local smoke test"
  capacity = 6
  pricePerHour = 150000
  imageUrl = "https://example.com/smoke-room.jpg"
  status = "ACTIVE"
}
Assert-True (-not [string]::IsNullOrWhiteSpace($space.id)) "Create space did not return id"

Write-Host "Creating availability rule..."
$rule = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/admin/spaces/$($space.id)/availability-rules" -Token $adminToken -Body @{
  dayOfWeek = $dayOfWeek
  startTime = "08:00:00"
  endTime = "18:00:00"
  active = $true
}
Assert-True (-not [string]::IsNullOrWhiteSpace($rule.id)) "Create availability rule did not return id"

Write-Host "Listing availability rules..."
$rules = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/staff/spaces/$($space.id)/availability-rules" -Token $adminToken
Assert-True (($rules | Measure-Object).Count -ge 1) "Expected at least one availability rule"

Write-Host "Creating blocked slot..."
$blockedStartAt = $bookingDate.AddHours(12).ToString("yyyy-MM-ddTHH:mm:ss")
$blockedEndAt = $bookingDate.AddHours(13).ToString("yyyy-MM-ddTHH:mm:ss")
$blockedSlot = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/staff/spaces/$($space.id)/blocked-slots" -Token $adminToken -Body @{
  startAt = $blockedStartAt
  endAt = $blockedEndAt
  reason = "Created by local smoke test"
}
Assert-True (-not [string]::IsNullOrWhiteSpace($blockedSlot.id)) "Create blocked slot did not return id"

Write-Host "Listing blocked slots..."
$blockedSlots = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/staff/spaces/$($space.id)/blocked-slots?date=$dateParam" -Token $adminToken
$createdBlockedSlot = $blockedSlots | Where-Object { $_.id -eq $blockedSlot.id } | Select-Object -First 1
Assert-True ($null -ne $createdBlockedSlot) "Created blocked slot not found in blocked slot list"

Write-Host "Registering customer..."
$customerEmail = "smoke-$runId@coworkly.local"
$customer = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/auth/register" -Body @{
  fullName = "Smoke Customer"
  email = $customerEmail
  password = "Customer123!"
}
$customerToken = $customer.accessToken
Assert-True (-not [string]::IsNullOrWhiteSpace($customerToken)) "Customer register did not return access token"

Write-Host "Creating booking..."
$booking = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/bookings" -Token $customerToken -Body @{
  spaceId = $space.id
  startAt = $startAt
  endAt = $endAt
  notes = "Created by local smoke test"
}
Assert-True ($booking.status -eq "PENDING") "Expected new booking status PENDING"
Assert-True ($booking.paymentStatus -eq "UNPAID") "Expected new booking payment status UNPAID"

Write-Host "Checking invoice..."
$payment = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/bookings/$($booking.id)/payment" -Token $customerToken
Assert-True ($payment.status -eq "UNPAID") "Expected payment status UNPAID"

Write-Host "Simulating successful payment..."
$paidPayment = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/payments/$($payment.id)/simulate-success" -Token $customerToken
Assert-True ($paidPayment.status -eq "PAID") "Expected payment status PAID"

Write-Host "Checking availability reflects booking..."
$availability = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/spaces/$($space.id)/availability?date=$dateParam"
$bookedSlot = $availability.slots | Where-Object { $_.startAt -eq $startAt -and $_.endAt -eq $endAt } | Select-Object -First 1
Assert-True ($null -ne $bookedSlot) "Booked slot not found in availability response"
Assert-True ($bookedSlot.available -eq $false) "Expected booked slot to be unavailable"

Write-Host "Smoke test passed."
Write-Host "Space ID: $($space.id)"
Write-Host "Booking ID: $($booking.id)"
