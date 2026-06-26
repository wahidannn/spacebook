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
$bookingDate = (Get-Date).Date.AddDays(2)
$dayOfWeek = (($bookingDate.DayOfWeek.value__ + 6) % 7) + 1
$dateParam = $bookingDate.ToString("yyyy-MM-dd")
$customerEmail = "customer-smoke-$runId@coworkly.local"
$customerPassword = "Customer123!"

Write-Host "Checking backend health..."
$health = Invoke-Json -Method "GET" -Uri "$BaseUrl/actuator/health"
Assert-True ($health.status -eq "UP") "Expected backend health status UP"

Write-Host "Logging in admin for test space setup..."
$adminLogin = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/auth/login" -Body @{
  email = $AdminEmail
  password = $AdminPassword
}
$adminToken = $adminLogin.accessToken
Assert-True (-not [string]::IsNullOrWhiteSpace($adminToken)) "Admin login did not return access token"

Write-Host "Creating customer smoke space..."
$space = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/admin/spaces" -Token $adminToken -Body @{
  name = "Customer Smoke Room $runId"
  type = "MEETING_ROOM"
  description = "Customer smoke test room"
  capacity = 8
  pricePerHour = 125000
  imageUrl = "https://images.unsplash.com/photo-1497366754035-f200968a6e72"
  status = "ACTIVE"
}
Assert-True (-not [string]::IsNullOrWhiteSpace($space.id)) "Create space did not return id"

Write-Host "Creating availability rule for customer smoke date..."
$rule = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/admin/spaces/$($space.id)/availability-rules" -Token $adminToken -Body @{
  dayOfWeek = $dayOfWeek
  startTime = "09:00:00"
  endTime = "17:00:00"
  active = $true
}
Assert-True (-not [string]::IsNullOrWhiteSpace($rule.id)) "Create availability rule did not return id"

Write-Host "Registering customer..."
$register = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/auth/register" -Body @{
  fullName = "Customer Smoke $runId"
  email = $customerEmail
  password = $customerPassword
}
$customerToken = $register.accessToken
Assert-True (-not [string]::IsNullOrWhiteSpace($customerToken)) "Register did not return customer token"

Write-Host "Logging in customer..."
$customerLogin = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/auth/login" -Body @{
  email = $customerEmail
  password = $customerPassword
}
Assert-True (-not [string]::IsNullOrWhiteSpace($customerLogin.accessToken)) "Customer login did not return token"

Write-Host "Listing spaces..."
$spaces = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/spaces"
$createdSpace = $spaces | Where-Object { $_.id -eq $space.id } | Select-Object -First 1
Assert-True ($null -ne $createdSpace) "Created space was not returned in public space list"

Write-Host "Checking availability..."
$availability = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/spaces/$($space.id)/availability?date=$dateParam"
$availableSlot = $availability.slots | Where-Object { $_.available -eq $true } | Select-Object -First 1
Assert-True ($null -ne $availableSlot) "Expected at least one available slot"

$startAt = $availableSlot.startAt
$endAt = $availableSlot.endAt

Write-Host "Creating customer booking..."
$booking = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/bookings" -Token $customerToken -Body @{
  spaceId = $space.id
  startAt = $startAt
  endAt = $endAt
  notes = "Created by customer smoke test"
}
Assert-True ($booking.status -eq "PENDING") "Expected booking status PENDING"
Assert-True ($booking.paymentStatus -eq "UNPAID") "Expected payment status UNPAID"

Write-Host "Fetching booking detail..."
$bookingDetail = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/bookings/$($booking.id)" -Token $customerToken
Assert-True ($bookingDetail.id -eq $booking.id) "Booking detail id mismatch"

Write-Host "Fetching booking payment..."
$payment = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/bookings/$($booking.id)/payment" -Token $customerToken
Assert-True ($payment.status -eq "UNPAID") "Expected invoice status UNPAID"

Write-Host "Simulating successful payment..."
$paidPayment = Invoke-Json -Method "POST" -Uri "$BaseUrl/api/v1/payments/$($payment.id)/simulate-success" -Token $customerToken
Assert-True ($paidPayment.status -eq "PAID") "Expected payment status PAID"

Write-Host "Verifying booking is confirmed..."
$confirmedBooking = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/bookings/$($booking.id)" -Token $customerToken
Assert-True ($confirmedBooking.status -eq "CONFIRMED") "Expected booking status CONFIRMED"
Assert-True ($confirmedBooking.paymentStatus -eq "PAID") "Expected booking payment status PAID"

Write-Host "Verifying booked slot is unavailable..."
$updatedAvailability = Invoke-Json -Method "GET" -Uri "$BaseUrl/api/v1/spaces/$($space.id)/availability?date=$dateParam"
$bookedSlot = $updatedAvailability.slots | Where-Object { $_.startAt -eq $startAt -and $_.endAt -eq $endAt } | Select-Object -First 1
Assert-True ($null -ne $bookedSlot) "Booked slot not found in updated availability"
Assert-True ($bookedSlot.available -eq $false) "Expected booked slot to be unavailable"

Write-Host "Customer smoke test passed."
Write-Host "Customer email: $customerEmail"
Write-Host "Space ID: $($space.id)"
Write-Host "Booking ID: $($booking.id)"
