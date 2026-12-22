$ErrorActionPreference = 'Stop'
$calismaDizini = Join-Path $env:LOCALAPPDATA 'KahveFaliRuntime'
$jdk = Get-ChildItem -Path $calismaDizini -Directory -Filter 'jdk*' | Select-Object -First 1
$mysql = Get-ChildItem -Path $calismaDizini -Directory -Filter 'mysql-8.4*' | Select-Object -First 1
$veriDizini = Join-Path $calismaDizini 'mysql-data'
$parolaDosyasi = Join-Path $calismaDizini 'mysql-app-password'
if (!$jdk -or !$mysql -or !(Test-Path -LiteralPath $parolaDosyasi)) {
    throw 'Yerel çalışma ortamı bulunamadı. README.md içindeki Windows kurulumunu kullan.'
}

$env:JAVA_HOME = $jdk.FullName
$env:FAL_DB_KULLANICI = 'kahve_fali'
$env:FAL_DB_PAROLA = [IO.File]::ReadAllText($parolaDosyasi)
try {
    $mysqlDinliyor = Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue
    if (!$mysqlDinliyor) {
        $mysqlArgumanlari = @(
            '--no-defaults'
            ('--basedir="{0}"' -f $mysql.FullName)
            ('--datadir="{0}"' -f $veriDizini)
            '--bind-address=127.0.0.1'
            '--mysqlx=OFF'
            '--port=3306'
            '--console'
        )
        $mysqlSecenekleri = @{
            FilePath = Join-Path $mysql.FullName 'bin/mysqld.exe'
            ArgumentList = $mysqlArgumanlari
            WindowStyle = 'Hidden'
            RedirectStandardOutput = Join-Path $calismaDizini 'mysql.stdout.log'
            RedirectStandardError = Join-Path $calismaDizini 'mysql.stderr.log'
        }
        Start-Process @mysqlSecenekleri
        $sureSiniri = (Get-Date).AddSeconds(20)
        while (!(Get-NetTCPConnection -LocalPort 3306 -State Listen -ErrorAction SilentlyContinue)) {
            if ((Get-Date) -gt $sureSiniri) {
                throw "MySQL açılamadı. Günlük: $calismaDizini\mysql.stderr.log"
            }
            Start-Sleep -Milliseconds 500
        }
    }

    Push-Location -LiteralPath $PSScriptRoot
    try {
        # Yerel şablonları ve stil dosyalarını aynı kaynak dizininden yükle.
        $kaynakUri = ([Uri](Join-Path $PSScriptRoot 'src/main/resources')).AbsoluteUri.TrimEnd('/')
        $uygulamaArgumanlari = @(
            '--spring.thymeleaf.cache=false'
            "--spring.thymeleaf.prefix=$kaynakUri/templates/"
            "--spring.web.resources.static-locations=$kaynakUri/static/"
        ) -join ' '
        & ".\mvnw.cmd" spring-boot:run "-Dspring-boot.run.arguments=$uygulamaArgumanlari"
        if ($LASTEXITCODE) { throw 'Spring Boot başlatılamadı.' }
    } finally {
        Pop-Location
    }
} finally {
    Remove-Item Env:FAL_DB_PAROLA -ErrorAction SilentlyContinue
}
