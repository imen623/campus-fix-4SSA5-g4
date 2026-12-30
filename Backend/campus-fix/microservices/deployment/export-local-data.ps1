param(
    [string]$MySqlDirectory = 'C:\xampp\mysql\bin',
    [string]$MySqlHost = '127.0.0.1',
    [int]$MySqlPort = 3306,
    [string]$MySqlUser = 'root',
    [string]$MongoUri = 'mongodb://127.0.0.1:27017/?replicaSet=rs0&serverSelectionTimeoutMS=5000',
    [string]$MongoDriverClasspath = '',
    [string]$AccountPassword = 'azerty'
)

# Reads local databases only. MYSQL_PWD may be set for a password-protected MySQL.
$ErrorActionPreference = 'Stop'
$utf8 = New-Object System.Text.UTF8Encoding($false)
$mysql = Join-Path $MySqlDirectory 'mysql.exe'
$dump = Join-Path $MySqlDirectory 'mysqldump.exe'
if (-not (Test-Path -LiteralPath $mysql)) { $mysql = (Get-Command mysql.exe -ErrorAction Stop).Source }
if (-not (Test-Path -LiteralPath $dump)) { $dump = (Get-Command mysqldump.exe -ErrorAction Stop).Source }
$mysqlArgs = @('--protocol=TCP', "--host=$MySqlHost", "--port=$MySqlPort", "--user=$MySqlUser", '--default-character-set=utf8mb4', '--batch', '--raw', '--skip-column-names')
function Read-Sql([string]$Query) {
    $rows = & $mysql @mysqlArgs "--execute=$Query"
    if ($LASTEXITCODE -ne 0) { throw 'Lecture MySQL interrompue.' }
    return $rows
}

if (-not $MongoDriverClasspath) {
    $repository = Join-Path $env:USERPROFILE '.m2\repository\org\mongodb'
    $sync = Get-ChildItem -Path (Join-Path $repository 'mongodb-driver-sync\*\mongodb-driver-sync-*.jar') |
        Where-Object { $_.Name -notmatch '(sources|javadoc)' } | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $sync) { throw 'Compiler GreenCampus une fois, ou fournir -MongoDriverClasspath avec les trois JAR MongoDB.' }
    $version = $sync.Directory.Name
    $jars = @($sync.FullName, (Join-Path $repository "mongodb-driver-core\$version\mongodb-driver-core-$version.jar"), (Join-Path $repository "bson\$version\bson-$version.jar"))
    foreach ($jar in $jars) { if (-not (Test-Path -LiteralPath $jar)) { throw "JAR manquant : $jar" } }
    $MongoDriverClasspath = $jars -join [IO.Path]::PathSeparator
}
Get-Command java -ErrorAction Stop | Out-Null
$stage = Join-Path $PSScriptRoot ('.work\export-' + [guid]::NewGuid().ToString('N'))
foreach ($folder in 'mysql', 'mongodb', 'keycloak') {
    New-Item -ItemType Directory -Path (Join-Path $stage $folder) -Force | Out-Null
}
$schemas = @('campus_fix_user', 'campusfix_intervention', 'maintenance', 'lostfound_db', 'event_db', 'training_db', 'room_resource_db')
$sqlSummary = [ordered]@{}
foreach ($schema in $schemas) {
    $file = Join-Path $stage "mysql\$schema.sql"
    & $dump "--host=$MySqlHost" "--port=$MySqlPort" "--user=$MySqlUser" --protocol=TCP --single-transaction --skip-lock-tables --default-character-set=utf8mb4 --skip-comments --skip-dump-date --skip-add-locks --hex-blob --complete-insert --skip-extended-insert --databases $schema "--result-file=$file"
    if ($LASTEXITCODE -ne 0) { throw "Export interrompu : $schema" }
    if ($schema -eq 'event_db') {
        # Legacy club_id is no longer mapped by Evenement. Keep its data and allow new inserts.
        $sql = [IO.File]::ReadAllText($file, $utf8)
        $eventsTable = [regex]::Match($sql, '(?ms)^CREATE TABLE `evenements` \(\r?\n.*?^\) ENGINE=[^\r\n]+;')
        if ($eventsTable.Success) {
            $tableSql = [regex]::Replace($eventsTable.Value, '(?m)^(  `club_id` bigint(?:\([0-9]+\))?(?: unsigned)? )NOT NULL,(\r?)$', '${1}DEFAULT NULL,${2}')
            $sql = $sql.Replace($eventsTable.Value, $tableSql)
            [IO.File]::WriteAllText($file, $sql, $utf8)
        }
    }
    $counts = [ordered]@{}
    $tables = @(Read-Sql "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='$schema' AND TABLE_TYPE='BASE TABLE' ORDER BY TABLE_NAME")
    foreach ($table in $tables) {
        if ($table -notmatch '^[a-zA-Z0-9_]+$') { throw "Table non prise en charge : $table" }
        $counts[$table] = [long](Read-Sql ('SELECT COUNT(*) FROM `{0}`.`{1}`' -f $schema, $table))
    }
    $sqlSummary[$schema] = $counts
    Write-Host "$schema : export termine."
}
& java -cp $MongoDriverClasspath (Join-Path $PSScriptRoot 'ExportMongo.java') $MongoUri campusfix_greencampus (Join-Path $stage 'mongodb')
if ($LASTEXITCODE -ne 0) { throw 'Export MongoDB interrompu.' }

# Keep the exact Keycloak IDs used by User and Intervention. Passwords in the local realm are untouched.
$template = Join-Path (Split-Path (Split-Path $PSScriptRoot -Parent) -Parent) 'keycloak\realm-export.json'
$realm = [IO.File]::ReadAllText($template, $utf8) | ConvertFrom-Json
$humanUsers = @()
$roles = @($realm.roles.realm | ForEach-Object { $_.name })
$query = @'
SELECT REPLACE(TO_BASE64(JSON_OBJECT('id',keycloak_id,'username',username,'email',email,'firstName',prenom,'lastName',nom,'role',role,'enabled',statut='ACTIF')),CHAR(10),'') FROM campus_fix_user.utilisateurs ORDER BY id
'@
foreach ($encoded in @(Read-Sql $query)) {
    $user = $utf8.GetString([Convert]::FromBase64String($encoded)) | ConvertFrom-Json
    if (-not $user.id -or -not $user.username) { throw 'Un utilisateur ne possede pas de lien Keycloak ; export interrompu.' }
    if ($roles -notcontains $user.role) { throw "Role absent du realm : $($user.role)" }
    $humanUsers += [ordered]@{
        id = $user.id; username = $user.username; email = $user.email
        firstName = $user.firstName; lastName = $user.lastName
        enabled = [bool]$user.enabled; emailVerified = $true; requiredActions = @()
        realmRoles = @('default-roles-campus-fix', $user.role)
        credentials = @(@{ type = 'password'; value = $AccountPassword; temporary = $false })
    }
}
$realm.users = @($realm.users | Where-Object { $_.serviceAccountClientId }) + $humanUsers
foreach ($client in $realm.clients) {
    if ($client.clientId -eq 'campusfix-frontend') {
        $client.rootUrl = '${FRONTEND_PUBLIC_URL}'
        $client.adminUrl = '${FRONTEND_PUBLIC_URL}'
        $client.baseUrl = '${FRONTEND_PUBLIC_URL}/'
        $client.redirectUris = @($client.redirectUris) + '${FRONTEND_PUBLIC_URL}/*'
        $client.webOrigins = @($client.webOrigins) + '${FRONTEND_PUBLIC_URL}'
    }
    if ($client.clientId -eq 'campusfix-gateway') {
        $client.rootUrl = '${GATEWAY_PUBLIC_URL}'
        $client.adminUrl = '${GATEWAY_PUBLIC_URL}'
        $client.baseUrl = '${GATEWAY_PUBLIC_URL}/swagger-ui.html'
        $client.redirectUris = @($client.redirectUris) + '${GATEWAY_PUBLIC_URL}/login/oauth2/code/keycloak'
        $client.webOrigins = @($client.webOrigins) + '${GATEWAY_PUBLIC_URL}'
        $client.attributes.'post.logout.redirect.uris' = 'http://localhost:8089/swagger-ui.html##${GATEWAY_PUBLIC_URL}/swagger-ui.html'
    }
}
[IO.File]::WriteAllText((Join-Path $stage 'keycloak\campus-fix-realm.json'), ($realm | ConvertTo-Json -Depth 100) + "`n", $utf8)
$manifest = [ordered]@{
    exportedAt = [DateTime]::UtcNow.ToString('o')
    mysql = $sqlSummary
    mongodb = ([IO.File]::ReadAllText((Join-Path $stage 'mongodb\catalog.json'), $utf8) | ConvertFrom-Json)
    keycloak = @{ users = $humanUsers.Count; password = 'Voir README.md / AccountPassword du script' }
}
[IO.File]::WriteAllText((Join-Path $stage 'manifest.json'), ($manifest | ConvertTo-Json -Depth 30) + "`n", $utf8)
$destination = Join-Path $PSScriptRoot 'seed'
New-Item -ItemType Directory -Path $destination -Force | Out-Null
Copy-Item -Path (Join-Path $stage '*') -Destination $destination -Recurse -Force
Write-Host "Copie prete dans $destination : 7 bases MySQL, MongoDB et $($humanUsers.Count) comptes Keycloak."
Write-Host 'Inclure deployment/seed dans le prochain commit/push. Aucune base locale modifiee.'
