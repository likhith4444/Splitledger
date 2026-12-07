# Smoke test for expenses, balances, settle-up and payments.
# Run with the backend started:  powershell -ExecutionPolicy Bypass -File .\scripts\smoke-ledger.ps1
$api = "http://localhost:8080/api/v1"
$failures = 0

function Get-Token($name, $email) {
    $body = @{ name = $name; email = $email; password = "password123" } | ConvertTo-Json
    try {
        return (Invoke-RestMethod -Method Post -Uri "$api/auth/register" -ContentType "application/json" -Body $body).token
    } catch {
        $login = @{ email = $email; password = "password123" } | ConvertTo-Json
        return (Invoke-RestMethod -Method Post -Uri "$api/auth/login" -ContentType "application/json" -Body $login).token
    }
}

function Call($method, $path, $token, $body) {
    $params = @{ Method = $method; Uri = "$api$path"; Headers = @{ Authorization = "Bearer $token" } }
    if ($body) { $params.ContentType = "application/json"; $params.Body = ($body | ConvertTo-Json) }
    try {
        $data = Invoke-RestMethod @params
        return @{ Status = 200; Data = $data }
    } catch {
        return @{ Status = [int]$_.Exception.Response.StatusCode; Data = $null }
    }
}

function Check($label, $condition) {
    if ($condition) { Write-Host "PASS  $label" -ForegroundColor Green }
    else { Write-Host "FAIL  $label" -ForegroundColor Red; $script:failures++ }
}

function BalanceOf($balances, $id) { [long](@($balances | Where-Object { $_.userId -eq $id })[0].balanceCents) }

$alex  = Get-Token "Alex"  "alex@test.com"
$ben   = Get-Token "Ben"   "ben@test.com"
$chris = Get-Token "Chris" "chris@test.com"
$dana  = Get-Token "Dana"  "dana@test.com"
$alexId  = (Call Get "/users/me" $alex).Data.id
$benId   = (Call Get "/users/me" $ben).Data.id
$chrisId = (Call Get "/users/me" $chris).Data.id

$g = (Call Post "/groups" $alex @{ name = "Ledger test $(Get-Date -Format 'HHmmss')" }).Data.id
Call Post "/groups/$g/members" $alex @{ email = "ben@test.com" } | Out-Null
Call Post "/groups/$g/members" $alex @{ email = "chris@test.com" } | Out-Null

# The trip example: Alex $90, Ben $60, Chris $30, split between all three
$hotel = Call Post "/groups/$g/expenses" $alex  @{ description = "Hotel"; amountCents = 9000 }
Call Post "/groups/$g/expenses" $ben   @{ description = "Dinner"; amountCents = 6000 } | Out-Null
Call Post "/groups/$g/expenses" $chris @{ description = "Gas"; amountCents = 3000 } | Out-Null
Check "Expense saved with 3 participants" ($hotel.Data.participantCount -eq 3)

$list = Call Get "/groups/$g/expenses" $ben
Check "Ben sees all 3 expenses, newest first" ((@($list.Data).Count -eq 3) -and ($list.Data[0].description -eq "Gas"))

$bal = (Call Get "/groups/$g/balances" $ben).Data
Check "Balances: Alex +30, Ben 0, Chris -30" (((BalanceOf $bal $alexId) -eq 3000) -and ((BalanceOf $bal $benId) -eq 0) -and ((BalanceOf $bal $chrisId) -eq -3000))

$plan = @((Call Get "/groups/$g/settle-up" $alex).Data)
Check "Settle-up: one payment, Chris pays Alex 30" (($plan.Count -eq 1) -and ($plan[0].fromUserId -eq $chrisId) -and ($plan[0].toUserId -eq $alexId) -and ($plan[0].amountCents -eq 3000))

$benRecords = Call Post "/groups/$g/settlements" $ben @{ fromUserId = $chrisId; toUserId = $alexId; amountCents = 3000 }
Check "Ben can't record someone else's payment (403)" ($benRecords.Status -eq 403)

$paid = Call Post "/groups/$g/settlements" $chris @{ fromUserId = $chrisId; toUserId = $alexId; amountCents = 3000 }
Check "Chris records paying Alex" ($paid.Status -eq 200)

$bal = (Call Get "/groups/$g/balances" $alex).Data
Check "After payment everyone is at 0" (@($bal | Where-Object { $_.balanceCents -ne 0 }).Count -eq 0)
Check "Settle-up is now empty" (@((Call Get "/groups/$g/settle-up" $alex).Data).Count -eq 0)

# Rounding: $10.00 three ways must still balance to the cent
$snacks = Call Post "/groups/$g/expenses" $alex @{ description = "Snacks"; amountCents = 1000 }
$bal = (Call Get "/groups/$g/balances" $alex).Data
$sum = ($bal | Measure-Object -Property balanceCents -Sum).Sum
Check "Uneven split still sums to exactly 0" ($sum -eq 0)

$benDeletes = Call Delete "/groups/$g/expenses/$($snacks.Data.id)" $ben
Check "Ben can't delete Alex's expense (403)" ($benDeletes.Status -eq 403)
$alexDeletes = Call Delete "/groups/$g/expenses/$($snacks.Data.id)" $alex
Check "Alex deletes his own expense" ($alexDeletes.Status -eq 200)

$bal = (Call Get "/groups/$g/balances" $alex).Data
Check "Balances back to 0 after delete" (@($bal | Where-Object { $_.balanceCents -ne 0 }).Count -eq 0)

$bad = Call Post "/groups/$g/expenses" $alex @{ description = "Free"; amountCents = 0 }
Check "Zero amount is rejected (400)" ($bad.Status -eq 400)

$outsider = Call Get "/groups/$g/expenses" $dana
Check "Outsider can't see expenses (404)" ($outsider.Status -eq 404)

Write-Host ""
if ($failures -eq 0) { Write-Host "All checks passed." -ForegroundColor Green }
else { Write-Host "$failures check(s) failed." -ForegroundColor Red }
