$ErrorActionPreference = 'Stop'

$composeFile = Join-Path (Split-Path -Parent $PSScriptRoot) 'docker-compose.yml'
$envFile = Join-Path $PSScriptRoot '.env'

if (Test-Path $envFile) {
    foreach ($line in Get-Content -Path $envFile) {
        $trimmedLine = $line.Trim()
        if (-not $trimmedLine -or $trimmedLine.StartsWith('#')) {
            continue
        }

        $separator = $trimmedLine.IndexOf('=')
        if ($separator -le 0) {
            throw "Invalid environment entry in $envFile"
        }

        $name = $trimmedLine.Substring(0, $separator).Trim()
        $value = $trimmedLine.Substring($separator + 1).Trim()
        if ($name -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') {
            throw "Invalid environment variable name in $envFile"
        }
        if (
            $value.Length -ge 2 -and
            (($value.StartsWith('"') -and $value.EndsWith('"')) -or
                ($value.StartsWith("'") -and $value.EndsWith("'")))
        ) {
            $value = $value.Substring(1, $value.Length - 2)
        }

        [Environment]::SetEnvironmentVariable($name, $value, 'Process')
    }
}

$requiredVariables = @('GITHUB_CLIENT_ID', 'GITHUB_CLIENT_SECRET', 'TOKEN_ENCRYPTION_KEY')
$missingVariables = @(
    $requiredVariables | Where-Object {
        [string]::IsNullOrWhiteSpace([Environment]::GetEnvironmentVariable($_, 'Process'))
    }
)
if ($missingVariables.Count -gt 0) {
    throw "Set $($missingVariables -join ', ') in backend\.env (copy backend\.env.example) or in the process environment."
}

if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
    throw 'Docker is required to start PostgreSQL. Install/start Docker Desktop, then retry.'
}

docker compose -f $composeFile up --detach --wait postgres
if ($LASTEXITCODE -ne 0) {
    throw 'PostgreSQL did not become healthy. Check Docker Desktop and the PostgreSQL container logs.'
}

Push-Location $PSScriptRoot
try {
    & (Join-Path $PSScriptRoot 'mvnw.cmd') spring-boot:run
    exit $LASTEXITCODE
}
finally {
    Pop-Location
}
