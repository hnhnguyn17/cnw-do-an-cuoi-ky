param(
    [string]$BaseUrl = "http://localhost",
    [switch]$TestFailover
)

$ErrorActionPreference = "Stop"

$passed = 0
$failed = 0

function Assert-Check {
    param(
        [string]$Name,
        [bool]$Condition,
        [string]$Detail = ""
    )
    if ($Condition) {
        $script:passed++
        Write-Host "[PASS] $Name $Detail" -ForegroundColor Green
    } else {
        $script:failed++
        Write-Host "[FAIL] $Name $Detail" -ForegroundColor Red
    }
}

Write-Host "=== Atelier Da — Infrastructure, Load Balancing & Security Verification ===" -ForegroundColor Cyan
Write-Host "Target: $BaseUrl`n"

# 1. Nginx Health
try {
    $r = Invoke-WebRequest -Uri "$BaseUrl/nginx-health" -UseBasicParsing -TimeoutSec 5
    Assert-Check "Nginx health endpoint (/nginx-health)" ($r.StatusCode -eq 200) "(HTTP $($r.StatusCode))"
} catch {
    Assert-Check "Nginx health endpoint (/nginx-health)" $false "($($_.Exception.Message))"
}

# 2. Backend DB Health
try {
    $r = Invoke-WebRequest -Uri "$BaseUrl/health?db=true" -UseBasicParsing -TimeoutSec 5
    $json = $r.Content | ConvertFrom-Json
    Assert-Check "Tomcat + MySQL health (/health?db=true)" ($r.StatusCode -eq 200 -and $json.database -eq "UP") "(node=$($json.instanceId), db=$($json.database))"
} catch {
    Assert-Check "Tomcat + MySQL health (/health?db=true)" $false "($($_.Exception.Message))"
}

# 3. Security Headers Check
try {
    $r = Invoke-WebRequest -Uri "$BaseUrl/" -UseBasicParsing -TimeoutSec 5
    $h = $r.Headers
    Assert-Check "Security header X-Content-Type-Options=nosniff" ($h["X-Content-Type-Options"] -eq "nosniff")
    Assert-Check "Security header X-Frame-Options=DENY" ($h["X-Frame-Options"] -eq "DENY")
    Assert-Check "Security header Content-Security-Policy present" (-not [string]::IsNullOrWhiteSpace($h["Content-Security-Policy"]))
    Assert-Check "Security header Referrer-Policy present" (-not [string]::IsNullOrWhiteSpace($h["Referrer-Policy"]))
    Assert-Check "Load balancer node header X-Served-By present" (-not [string]::IsNullOrWhiteSpace($h["X-Served-By"])) "($($h['X-Served-By']))"
} catch {
    Assert-Check "Home page & security headers" $false "($($_.Exception.Message))"
}

# 4. Load Balancing & CustomConnectionPool Metrics (20 concurrent/rapid calls)
$nodesSeen = @{}
$poolValid = $true
$lastStats = $null

$jobs = 1..20 | ForEach-Object {
    Start-Job -ScriptBlock {
        param($url)
        $resp = Invoke-WebRequest -Uri "$url/api/system/metrics" -UseBasicParsing -TimeoutSec 5
        [PSCustomObject]@{
            ServedBy = $resp.Headers["X-Served-By"]
            Body     = $resp.Content
        }
    } -ArgumentList $BaseUrl
}
$results = $jobs | Wait-Job | Receive-Job
$jobs | Remove-Job -Force

foreach ($item in $results) {
    if ($item.ServedBy) {
        $nodesSeen[$item.ServedBy] = ($nodesSeen[$item.ServedBy] -as [int]) + 1
    }
    $m = $item.Body | ConvertFrom-Json
    $lastStats = $m.connectionPool
    if ($m.connectionPool.maxPoolSize -lt 5 -or $m.connectionPool.totalConnections -gt $m.connectionPool.maxPoolSize) {
        $poolValid = $false
    }
}
$nodeSummary = ($nodesSeen.GetEnumerator() | ForEach-Object { "$($_.Key)=$($_.Value)" }) -join ", "
Assert-Check "Nginx distributes traffic across both Tomcat nodes" ($nodesSeen.Count -ge 2) "($nodeSummary)"
Assert-Check "CustomConnectionPool metrics valid" ($poolValid -and $null -ne $lastStats) "(idle=$($lastStats.idleConnections), active=$($lastStats.activeConnections), max=$($lastStats.maxPoolSize))"

# 5. Stateless JWT Auth + Cookie Flags + RBAC (Customer -> 403 on /admin)
# Wait briefly so rate-limit burst resets cleanly
Start-Sleep -Seconds 2
$customerCookieHeader = $null
try {
    $loginReq = [System.Net.HttpWebRequest]::Create("$BaseUrl/login")
    $loginReq.Method = "POST"
    $loginReq.ContentType = "application/x-www-form-urlencoded"
    $loginReq.AllowAutoRedirect = $false
    $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes("email=khang%40gmail.com&password=123456")
    $loginReq.ContentLength = $bodyBytes.Length
    $stream = $loginReq.GetRequestStream()
    $stream.Write($bodyBytes, 0, $bodyBytes.Length)
    $stream.Close()
    $loginResp = $loginReq.GetResponse()
    $setCookies = $loginResp.Headers.GetValues("Set-Cookie")
    $authCookie = ($setCookies | Where-Object { $_ -like "AUTH_TOKEN=*" }) -join "; "
    $loginResp.Close()

    Assert-Check "Customer login issues AUTH_TOKEN cookie" (-not [string]::IsNullOrWhiteSpace($authCookie))
    Assert-Check "AUTH_TOKEN cookie has HttpOnly flag" ($authCookie -match "(?i)HttpOnly")
    Assert-Check "AUTH_TOKEN cookie has SameSite=Lax flag" ($authCookie -match "(?i)SameSite=Lax")

    if ($authCookie -match "AUTH_TOKEN=([^;]+)") {
        $customerCookieHeader = "AUTH_TOKEN=$($Matches[1])"
    }
} catch {
    Assert-Check "Customer login flow" $false "($($_.Exception.Message))"
}

if ($customerCookieHeader) {
    # Verify customer can access /orders across multiple requests
    $ordersOk = $true
    1..4 | ForEach-Object {
        $r = Invoke-WebRequest -Uri "$BaseUrl/orders" -Headers @{ Cookie = $customerCookieHeader } -UseBasicParsing -TimeoutSec 5
        if ($r.StatusCode -ne 200) { $ordersOk = $false }
    }
    Assert-Check "Stateless JWT stays valid across requests to /orders" $ordersOk

    # Verify customer receives 403 on /admin
    $adminStatus = 0
    try {
        $r = Invoke-WebRequest -Uri "$BaseUrl/admin" -Headers @{ Cookie = $customerCookieHeader } -UseBasicParsing -TimeoutSec 5
        $adminStatus = $r.StatusCode
    } catch [System.Net.WebException] {
        if ($_.Exception.Response) {
            $adminStatus = [int]$_.Exception.Response.StatusCode
        }
    }
    Assert-Check "RBAC blocks CUSTOMER on /admin with HTTP 403" ($adminStatus -eq 403) "(HTTP $adminStatus)"
}

# 6. Admin Login -> 200 on /admin
try {
    $loginReq = [System.Net.HttpWebRequest]::Create("$BaseUrl/login")
    $loginReq.Method = "POST"
    $loginReq.ContentType = "application/x-www-form-urlencoded"
    $loginReq.AllowAutoRedirect = $false
    $bodyBytes = [System.Text.Encoding]::UTF8.GetBytes("email=admin%40atelierda.vn&password=123456")
    $loginReq.ContentLength = $bodyBytes.Length
    $stream = $loginReq.GetRequestStream()
    $stream.Write($bodyBytes, 0, $bodyBytes.Length)
    $stream.Close()
    $loginResp = $loginReq.GetResponse()
    $setCookies = $loginResp.Headers.GetValues("Set-Cookie")
    $authCookie = ($setCookies | Where-Object { $_ -like "AUTH_TOKEN=*" }) -join "; "
    $loginResp.Close()

    $adminToken = ""
    if ($authCookie -match "AUTH_TOKEN=([^;]+)") {
        $adminToken = "AUTH_TOKEN=$($Matches[1])"
    }
    $r = Invoke-WebRequest -Uri "$BaseUrl/admin" -Headers @{ Cookie = $adminToken } -UseBasicParsing -TimeoutSec 5
    Assert-Check "RBAC allows ADMIN on /admin with HTTP 200" ($r.StatusCode -eq 200)
} catch {
    Assert-Check "Admin login & /admin access" $false "($($_.Exception.Message))"
}

# 7. Failover Test (optional)
if ($TestFailover) {
    Write-Host "`nTesting High Availability failover (stopping leathershop-tomcat-1)..." -ForegroundColor Yellow
    docker stop leathershop-tomcat-1 | Out-Null
    try {
        Start-Sleep -Seconds 2
        $r = Invoke-WebRequest -Uri "$BaseUrl/api/system/metrics" -UseBasicParsing -TimeoutSec 5
        $m = $r.Content | ConvertFrom-Json
        Assert-Check "Failover serves traffic from tomcat-node-2 while node-1 is down" ($r.StatusCode -eq 200 -and $m.instanceId -eq "tomcat-node-2") "(served by $($m.instanceId))"
    } catch {
        Assert-Check "Failover serves traffic from tomcat-node-2 while node-1 is down" $false "($($_.Exception.Message))"
    } finally {
        docker start leathershop-tomcat-1 | Out-Null
        Start-Sleep -Seconds 5
    }
}

# 8. Nginx Rate Limiting (burst > 25 triggers 429)
Start-Sleep -Seconds 2
$got429 = $false
$burstJobs = 1..45 | ForEach-Object {
    Start-Job -ScriptBlock {
        param($url)
        try {
            $resp = Invoke-WebRequest -Uri "$url/api/system/metrics" -UseBasicParsing -TimeoutSec 5
            return [int]$resp.StatusCode
        } catch [System.Net.WebException] {
            if ($_.Exception.Response) {
                return [int]$_.Exception.Response.StatusCode
            }
            return 0
        }
    } -ArgumentList $BaseUrl
}
$codes = $burstJobs | Wait-Job | Receive-Job
$burstJobs | Remove-Job -Force
$count429 = ($codes | Where-Object { $_ -eq 429 }).Count
$got429 = $count429 -gt 0
Assert-Check "Nginx rate limiting returns HTTP 429 on traffic burst" $got429 "(429 count=$count429 / 45)"

Write-Host "`n=== Summary: $passed passed, $failed failed ===" -ForegroundColor Cyan
if ($failed -gt 0) {
    exit 1
}
