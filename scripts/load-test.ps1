# Sends steady traffic to one leak scenario so the heap grows slowly, like in production.
#
# Usage:   .\scripts\load-test.ps1 -Scenario cache [-DelayMs 200] [-BaseUrl http://localhost:8080]
# Stop with Ctrl+C. Status (heap, cache size, meters) is printed every 20 requests.

param(
    [Parameter(Mandatory = $true)]
    [ValidateSet("cache", "threadlocal", "metrics")]
    [string]$Scenario,
    [int]$DelayMs = 200,
    [string]$BaseUrl = "http://localhost:8080"
)

switch ($Scenario) {
    "cache"       { $Method = "GET";  $Url = "$BaseUrl/api/reports/C-1001?from=2026-01-01&to=2026-03-31" }
    "threadlocal" { $Method = "GET";  $Url = "$BaseUrl/api/audit/ping" }
    "metrics"     { $Method = "POST"; $Url = "$BaseUrl/api/orders/simulate?count=1000" }
}

Write-Host "Scenario: $Scenario -> $Method $Url (every $DelayMs ms)"
$i = 0
while ($true) {
    $i++
    try {
        Invoke-RestMethod -Method $Method -Uri $Url | Out-Null
    } catch {
        Write-Host "Request $i failed: $($_.Exception.Message) - the app may be out of memory. Check the dumps folder."
    }
    if ($i % 20 -eq 0) {
        $status = Invoke-RestMethod -Uri "$BaseUrl/api/lab/status" -ErrorAction SilentlyContinue
        Write-Host "[$i requests] $($status | ConvertTo-Json -Compress)"
    }
    Start-Sleep -Milliseconds $DelayMs
}
