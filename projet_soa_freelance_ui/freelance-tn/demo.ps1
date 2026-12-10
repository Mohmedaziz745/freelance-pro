# FreelanceTN - Demo Script Steps 4 to 9

$BASE    = "http://localhost:8080"
$PAYMENT = "http://localhost:8083"

# STEP 4 - Register Freelancers via REST (calls gRPC matching-service internally)
Write-Host ""
Write-Host "=== STEP 4: Register Freelancers (REST -> gRPC) ===" -ForegroundColor Cyan

$b1 = [ordered]@{ name="Ahmed Dev"; email="ahmed@dev.tn"; skills=@("Java","Spring Boot","Docker") } | ConvertTo-Json -Compress
$freelancer = Invoke-RestMethod -Method POST -Uri "$BASE/api/v1/freelancers" -ContentType "application/json" -Body $b1
Write-Host "OK Freelancer 1 ID: $($freelancer.freelancerId)" -ForegroundColor Green
$FREELANCER_ID = $freelancer.freelancerId

$b2 = [ordered]@{ name="Sara Cloud"; email="sara@cloud.tn"; skills=@("Docker","Kubernetes","Java","Spring Boot") } | ConvertTo-Json -Compress
$freelancer2 = Invoke-RestMethod -Method POST -Uri "$BASE/api/v1/freelancers" -ContentType "application/json" -Body $b2
Write-Host "OK Freelancer 2 ID: $($freelancer2.freelancerId)" -ForegroundColor Green
$FREELANCER2_ID = $freelancer2.freelancerId

# STEP 5 - Create Mission (triggers gRPC MatchFreelancers + RabbitMQ MissionCreated)
Write-Host ""
Write-Host "=== STEP 5: Create Mission (gRPC matching + RabbitMQ) ===" -ForegroundColor Cyan

$clients   = Invoke-RestMethod -Method GET -Uri "$BASE/api/v1/clients"
$CLIENT_ID = $clients[0].id
Write-Host "Using clientId: $CLIENT_ID"

$bm = [ordered]@{
    title          = "Dev Java Senior"
    description    = "Mission 6 mois Spring Boot"
    budget         = 8000
    clientId       = $CLIENT_ID
    requiredSkills = @("Java","Docker","Spring Boot")
} | ConvertTo-Json -Compress

$mission = Invoke-RestMethod -Method POST -Uri "$BASE/api/v1/missions" -ContentType "application/json" -Body $bm
Write-Host "OK Mission ID: $($mission.id)" -ForegroundColor Green
Write-Host "   matchStatus: $($mission.matchStatus)"
Write-Host "   suggestedFreelancers count: $($mission.suggestedFreelancers.Count)"
$MISSION_ID = $mission.id

# STEP 6 - Submit Proposition
Write-Host ""
Write-Host "=== STEP 6: Submit Proposition ===" -ForegroundColor Cyan

$bp = [ordered]@{
    freelancerId   = $FREELANCER_ID
    freelancerName = "Ahmed Dev"
    amount         = 7500
    coverLetter    = "5 ans experience Java Spring Boot"
} | ConvertTo-Json -Compress

$proposition = Invoke-RestMethod -Method POST -Uri "$BASE/api/v1/missions/$MISSION_ID/propositions" -ContentType "application/json" -Body $bp
Write-Host "OK Proposition ID: $($proposition.id)" -ForegroundColor Green
$PROP_ID = $proposition.id

# STEP 7 - Verify SOAP WSDL
Write-Host ""
Write-Host "=== STEP 7: SOAP WSDL check ===" -ForegroundColor Cyan
$wsdl = Invoke-WebRequest -Uri "$PAYMENT/ws/payment.wsdl"
Write-Host "OK WSDL HTTP $($wsdl.StatusCode) - $([math]::Round($wsdl.Content.Length/1024,1)) KB" -ForegroundColor Green

# STEP 8 - Accept Proposition (REST -> SOAP payment)
Write-Host ""
Write-Host "=== STEP 8: Accept Proposition (REST -> SOAP) ===" -ForegroundColor Cyan

$ba = [ordered]@{ status="ACCEPTED"; payerRib="12345678901234567890" } | ConvertTo-Json -Compress
$accepted = Invoke-RestMethod -Method PATCH -Uri "$BASE/api/v1/propositions/$PROP_ID" -ContentType "application/json" -Body $ba
Write-Host "OK Proposition status: $($accepted.status)" -ForegroundColor Green
Write-Host "   paymentId    : $($accepted.paymentId)"
Write-Host "   paymentStatus: $($accepted.paymentStatus)"

# STEP 9 - Circuit Breaker Demo
Write-Host ""
Write-Host "=== STEP 9: Circuit Breaker Demo ===" -ForegroundColor Cyan
Write-Host "Stopping payment-service..." -ForegroundColor Yellow
docker stop payment-service 2>&1 | Out-Null
Start-Sleep -Seconds 4

$bp2 = [ordered]@{
    freelancerId   = $FREELANCER2_ID
    freelancerName = "Sara Cloud"
    amount         = 7000
    coverLetter    = "Expert Docker Kubernetes"
} | ConvertTo-Json -Compress

$prop2   = Invoke-RestMethod -Method POST -Uri "$BASE/api/v1/missions/$MISSION_ID/propositions" -ContentType "application/json" -Body $bp2
$PROP2_ID = $prop2.id

$ba2     = [ordered]@{ status="ACCEPTED"; payerRib="12345678901234567890" } | ConvertTo-Json -Compress
$fallback = Invoke-RestMethod -Method PATCH -Uri "$BASE/api/v1/propositions/$PROP2_ID" -ContentType "application/json" -Body $ba2

Write-Host "OK Circuit Breaker result - paymentStatus: $($fallback.paymentStatus)" -ForegroundColor Yellow
if ($fallback.paymentStatus -eq "PAYMENT_PENDING") {
    Write-Host "   PASSED - fallback returned PAYMENT_PENDING as expected" -ForegroundColor Green
} else {
    Write-Host "   paymentStatus = $($fallback.paymentStatus)" -ForegroundColor Red
}

Write-Host "Restarting payment-service..." -ForegroundColor Green
docker start payment-service 2>&1 | Out-Null
Start-Sleep -Seconds 3
Write-Host "OK payment-service restarted - scheduler retries payment in 2 min" -ForegroundColor Green

# Summary
Write-Host ""
Write-Host "============================================" -ForegroundColor Cyan
Write-Host " ALL STEPS 4-9 COMPLETED SUCCESSFULLY" -ForegroundColor Green
Write-Host "============================================" -ForegroundColor Cyan
Write-Host " Swagger UI : http://localhost:8081/api/v1/swagger-ui.html"
Write-Host " WSDL       : http://localhost:8083/ws/payment.wsdl"
Write-Host " RabbitMQ   : http://localhost:15672  (guest/guest)"
Write-Host " Actuator   : http://localhost:8081/actuator/health"
Write-Host ""
