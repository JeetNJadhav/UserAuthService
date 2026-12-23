# Run only on your local development stack. Creates one disposable user.
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:18000'
$web = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$email = 'phase1-' + [guid]::NewGuid().ToString('N') + '@example.com'
$password = [guid]::NewGuid().ToString('N') + 'Aa1!'
$credentials = @{ emailId = $email; password = $password }
$signup = $credentials.Clone()
$signup.firstName = 'Kafka'
$signup.lastName = 'Demo'

function Invoke-AuthCheck([string]$route, [hashtable]$payload, [int]$expected) {
    $csrf = Invoke-RestMethod -Uri "$base/auth/csrf" -WebSession $web
    if (!$csrf.token) { throw 'Missing CSRF token' }
    $parameters = @{
        Uri = "$base/auth/$route"
        Method = 'Post'
        WebSession = $web
        Headers = @{ 'X-CSRF-TOKEN' = $csrf.token }
        ContentType = 'application/json'
        UseBasicParsing = $true
    }
    if ($payload) { $parameters.Body = ($payload | ConvertTo-Json -Compress) }
    try {
        $status = [int](Invoke-WebRequest @parameters).StatusCode
    } catch {
        if (!$_.Exception.Response) { throw }
        $status = [int]$_.Exception.Response.StatusCode
    }
    Write-Host "$route HTTP $status"
    if ($status -ne $expected) { throw "Expected HTTP $expected for $route" }
}

Write-Host "Watch the consumer for $email and its userId"
Invoke-AuthCheck 'register' $signup 201
Invoke-AuthCheck 'register' $signup 409
Invoke-AuthCheck 'login' $credentials 200
Invoke-AuthCheck 'logout' $null 204
Write-Host 'HTTP checks passed. Verify one USER_REGISTERED record for this email and no login or logout records.'
