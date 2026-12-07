# Smoke test for the groups API. Run with the backend started:  .\scripts\smoke-groups.ps1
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

$alex  = Get-Token "Alex"  "alex@test.com"
$ben   = Get-Token "Ben"   "ben@test.com"
$chris = Get-Token "Chris" "chris@test.com"

$created = Call Post "/groups" $alex @{ name = "Miami trip" }
$groupId = $created.Data.id
Check "Alex creates a group and is OWNER" ($created.Data.myRole -eq "OWNER")

$added = Call Post "/groups/$groupId/members" $alex @{ email = "ben@test.com" }
Check "Owner adds Ben by email" ($added.Data.members.Count -eq 2)

$dup = Call Post "/groups/$groupId/members" $alex @{ email = "ben@test.com" }
Check "Adding Ben twice is rejected (409)" ($dup.Status -eq 409)

$unknown = Call Post "/groups/$groupId/members" $alex @{ email = "nobody@test.com" }
Check "Unknown email is rejected (404)" ($unknown.Status -eq 404)

$benView = Call Get "/groups/$groupId" $ben
Check "Ben (member) can see the group" ($benView.Data.myRole -eq "MEMBER")

$benAdds = Call Post "/groups/$groupId/members" $ben @{ email = "chris@test.com" }
Check "Ben (not owner) cannot add members (403)" ($benAdds.Status -eq 403)

$chrisView = Call Get "/groups/$groupId" $chris
Check "Chris (outsider) cannot see the group (404)" ($chrisView.Status -eq 404)

$benList = Call Get "/groups" $ben
Check "Group appears in Ben's list" (@($benList.Data | Where-Object { $_.id -eq $groupId }).Count -eq 1)

$noToken = Call Get "/groups" ""
Check "No token is rejected (401)" ($noToken.Status -eq 401)

Write-Host ""
if ($failures -eq 0) { Write-Host "All checks passed." -ForegroundColor Green }
else { Write-Host "$failures check(s) failed." -ForegroundColor Red }
