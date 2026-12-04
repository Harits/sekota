# Starts (or stops) the Sekota web development stack on this Windows machine.
#
#   .\scripts\dev-web.ps1              start, reuse existing build
#   .\scripts\dev-web.ps1 -Build       rebuild the Wasm distribution first
#   .\scripts\dev-web.ps1 -Rebuild     also rebuild the container image
#   .\scripts\dev-web.ps1 -Stop        stop the tunnel and the stack
#
# The script absorbs the WSL/Podman traps documented in the podman-wsl-dev skill:
# Podman Desktop holding the docker_engine pipe, a recorded SSH port that no
# longer matches the VM, and the need for an SSH tunnel because this kernel
# cannot publish container ports.

[CmdletBinding()]
param(
    [switch]$Stop,
    [switch]$Build,
    [switch]$Rebuild,
    [int]$Port = 8090
)

# Native tools (podman, wsl) write warnings such as "your 131072x1 screen size is
# bogus" to stderr; under 'Stop' PowerShell turns those into terminating errors.
# Failures that matter are detected through $LASTEXITCODE and explicit throws.
$ErrorActionPreference = 'Continue'
$Root = Split-Path -Parent $PSScriptRoot
$Machine = 'podman-machine-default'
$Dist = Join-Path $Root 'app\webApp\build\dist\wasmJs\productionExecutable'
$Identity = Join-Path $env:USERPROFILE '.local\share\containers\podman\machine\machine'
$MachineJson = Join-Path $env:USERPROFILE '.config\containers\podman\machine\wsl\podman-machine-default.json'
$PortAlloc = Join-Path $env:USERPROFILE '.local\share\containers\podman\machine\port-alloc.dat'
$PidFile = Join-Path $env:TEMP 'sekota-dev-tunnel.pid'

function Write-Step($Message) { Write-Host "==> $Message" -ForegroundColor Cyan }
function Write-Note($Message) { Write-Host "    $Message" -ForegroundColor DarkGray }

# Windows PowerShell 5.1 writes a UTF-8 BOM with `Set-Content -Encoding utf8`, and
# Podman refuses its own config with "invalid character 'ï'" when that happens.
# These files must be written BOM-free.
function Write-Utf8NoBom([string]$Path, [string]$Text) {
    [System.IO.File]::WriteAllText($Path, $Text, (New-Object System.Text.UTF8Encoding($false)))
}

function Get-PodmanCompose {
    $candidates = @(
        (Join-Path $env:USERPROFILE 'AppData\Roaming\Python\Python313\Scripts\podman-compose.exe'),
        (Join-Path $env:USERPROFILE 'AppData\Roaming\Python\Python312\Scripts\podman-compose.exe')
    )
    foreach ($c in $candidates) { if (Test-Path $c) { return $c } }
    $cmd = Get-Command podman-compose -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    throw 'podman-compose tidak ditemukan. Jalankan: python -m pip install --user podman-compose'
}

function Stop-DevTunnel {
    if (Test-Path $PidFile) {
        $tunnelPid = (Get-Content $PidFile -Raw).Trim()
        if ($tunnelPid) {
            Stop-Process -Id $tunnelPid -Force -ErrorAction SilentlyContinue
        }
        Remove-Item $PidFile -Force -ErrorAction SilentlyContinue
    }
    # Also catch a tunnel started outside this script.
    Get-CimInstance Win32_Process -Filter "Name='ssh.exe'" -ErrorAction SilentlyContinue |
        Where-Object { $_.CommandLine -match "sekota|containers[/\\]podman[/\\]machine" -and $_.CommandLine -match "-L\s+0?\.?0?\.?0?\.?0?:$Port" } |
        ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
}

function Get-VmSshPort {
    $out = & wsl -d $Machine -- sh -c "ss -ltn 2>/dev/null | grep -oE ':(5|6)[0-9]{4}' | head -n 1" 2>$null
    if (-not $out) { return $null }
    return [int](($out -join '').Trim().TrimStart(':') -replace '\D', '')
}

function Sync-Connection([int]$ActualPort) {
    $configured = $null
    if (Test-Path $MachineJson) {
        $m = [regex]::Match((Get-Content $MachineJson -Raw), '"Port":(\d+)')
        if ($m.Success) { $configured = [int]$m.Groups[1].Value }
    }
    $currentUri = (podman system connection list --format '{{.URI}}' 2>$null | Select-Object -First 1)
    $uriPort = $null
    if ($currentUri -match ':(\d+)/') { $uriPort = [int]$Matches[1] }

    if ($configured -eq $ActualPort -and $uriPort -eq $ActualPort) {
        Write-Note "Port SSH sudah selaras ($ActualPort)."
        return
    }

    Write-Step "Menyelaraskan port SSH (konfigurasi=$configured, VM=$ActualPort)"
    $json = [System.IO.File]::ReadAllText($MachineJson) -replace '"Port":\d+', "`"Port`":$ActualPort"
    Write-Utf8NoBom $MachineJson $json
    if (Test-Path $PortAlloc) { Write-Utf8NoBom $PortAlloc "[$ActualPort]" }

    podman system connection remove --all 2>$null | Out-Null
    podman system connection add $Machine --identity $Identity `
        "ssh://user@127.0.0.1:$ActualPort/run/user/1000/podman/podman.sock" 2>$null | Out-Null
    podman system connection default $Machine 2>$null | Out-Null
}

if ($Stop) {
    Write-Step 'Menghentikan tunnel'
    Stop-DevTunnel
    Write-Step 'Menghentikan stack'
    $pc = Get-PodmanCompose
    Push-Location $Root
    try {
        & $pc -f compose.yaml -f compose.development.yaml --env-file .env.development down 2>&1 | Out-Null
    } catch {
        Write-Note "Lewati: $($_.Exception.Message)"
    } finally { Pop-Location }
    Write-Host 'Selesai.' -ForegroundColor Green
    exit 0
}

Push-Location $Root
try {
    if (-not (Test-Path '.env.development')) {
        Copy-Item '.env.development.example' '.env.development'
        Write-Host '.env.development dibuat dari contoh. Periksa SEKOTA_FORMSUBMIT_TO.' -ForegroundColor Yellow
    }

    Write-Step 'Menutup Podman Desktop jika sedang berjalan'
    $desk = Get-Process 'Podman Desktop' -ErrorAction SilentlyContinue
    if ($desk) { $desk | Stop-Process -Force; Start-Sleep -Seconds 2; Write-Note 'ditutup' }
    else { Write-Note 'tidak berjalan' }

    # `podman machine list` reports false even while the VM is up (the state file is
    # never updated when API forwarding fails), and every `podman machine start`
    # reallocates the SSH port. So the VM itself is probed first: a listening sshd
    # means it is already running and must not be started again.
    $sshPort = Get-VmSshPort
    if ($sshPort) {
        Write-Note "VM sudah berjalan (SSH $sshPort)"
    } else {
        Write-Step "Menjalankan mesin $Machine"
        # This can exit non-zero on the docker_engine pipe while the VM still comes up,
        # so the result is ignored and the port is polled instead.
        podman machine start 2>&1 | Out-Null
        for ($i = 0; $i -lt 30; $i++) {
            Start-Sleep -Seconds 2
            $sshPort = Get-VmSshPort
            if ($sshPort) { break }
        }
    }
    if (-not $sshPort) { throw 'VM Podman tidak menyediakan port SSH. Coba: wsl --shutdown lalu jalankan ulang skrip ini.' }

    Sync-Connection $sshPort

    Write-Step 'Memeriksa koneksi Podman'
    $null = podman ps 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw 'podman ps gagal setelah penyelarasan port. Jalankan: podman system connection list'
    }

    if ($Build -or $Rebuild) {
        Write-Step 'Membangun distribusi Wasm'
        & .\gradlew.bat :app:webApp:wasmJsBrowserDistribution
        if ($LASTEXITCODE -ne 0) { throw 'Build Wasm gagal.' }
    }

    $pc = Get-PodmanCompose
    $composeArgs = @('-f', 'compose.yaml', '-f', 'compose.development.yaml')
    if (Test-Path $Dist) {
        # Serve the freshly built files instead of the copy baked into the image.
        $override = Join-Path $Root 'build\verify\compose.local.yaml'
        New-Item -ItemType Directory -Force (Split-Path $override) | Out-Null
        Write-Utf8NoBom $override (@(
            'services:',
            '  sekota:',
            '    volumes:',
            '      - ./app/webApp/build/dist/wasmJs/productionExecutable:/opt/sekota/web:ro'
        ) -join "`r`n")
        $composeArgs += @('-f', $override)
        Write-Note 'memakai build Wasm lokal (tanpa rebuild image)'
    }

    $upArgs = $composeArgs + @('--env-file', '.env.development', 'up', '-d')
    if ($Rebuild) { $upArgs += '--build' }
    Write-Step 'Menjalankan stack'
    & $pc @upArgs 2>&1 | Select-Object -Last 3 | ForEach-Object { Write-Note $_ }

    Write-Step 'Menunggu container sehat'
    $healthy = $false
    for ($i = 0; $i -lt 45; $i++) {
        Start-Sleep -Seconds 2
        $status = (podman inspect sekota-dev --format '{{.State.Health.Status}}' 2>$null)
        if ($status -eq 'healthy') { $healthy = $true; break }
        if ($status -eq 'unhealthy') { break }
    }
    if (-not $healthy) { Write-Host 'Container belum sehat; cek: podman logs sekota-dev' -ForegroundColor Yellow }

    Stop-DevTunnel
    Write-Step "Membuka tunnel pada port $Port"
    $tunnel = Start-Process -FilePath (Get-Command ssh).Source -WindowStyle Hidden -PassThru -ArgumentList @(
        '-i', "`"$Identity`"", '-p', $sshPort, '-N',
        '-o', 'StrictHostKeyChecking=no', '-o', 'UserKnownHostsFile=/dev/null',
        '-o', 'ExitOnForwardFailure=yes',
        '-L', "0.0.0.0:$Port`:127.0.0.1:8090", 'user@127.0.0.1'
    )
    Set-Content $PidFile $tunnel.Id -Encoding utf8

    $ok = $false
    for ($i = 0; $i -lt 15; $i++) {
        Start-Sleep -Seconds 1
        try {
            if ((Invoke-WebRequest "http://127.0.0.1:$Port/health" -TimeoutSec 3 -UseBasicParsing).Content -match 'ok') { $ok = $true; break }
        } catch { }
    }

    $lan = (Get-NetIPAddress -AddressFamily IPv4 |
        Where-Object { $_.IPAddress -notlike '127.*' -and $_.IPAddress -notlike '192.168.80.*' -and $_.IPAddress -notlike '172.23.*' } |
        Select-Object -First 1).IPAddress

    Write-Host ''
    if ($ok) {
        Write-Host "Siap. Buka http://127.0.0.1:$Port" -ForegroundColor Green
        if ($lan) { Write-Host "       dari perangkat lain: http://${lan}:$Port" -ForegroundColor Green }
    } else {
        Write-Host 'Tunnel terbuka tetapi /health belum merespons. Cek: podman logs sekota-dev' -ForegroundColor Yellow
    }
    Write-Host 'Hentikan dengan: .\scripts\dev-web.ps1 -Stop' -ForegroundColor DarkGray
} finally {
    Pop-Location
}
