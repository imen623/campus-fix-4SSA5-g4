# Prepare le Keycloak LOCAL (conteneur "keycloak") pour tester le front-end :
# client campusfix-frontend + deux comptes de test (admin.test et etudiant.test).
# Les mots de passe sont demandes a l'execution et ne sont ecrits nulle part.
$ErrorActionPreference = 'Stop'
$docker = "$env:LOCALAPPDATA\Programs\DockerDesktop\resources\bin\docker.exe"
if (-not (Test-Path $docker)) { $docker = 'docker' }
$kc = '/opt/keycloak/bin/kcadm.sh'

Write-Host "1. Mot de passe de l'administrateur Keycloak (celui choisi au lancement du conteneur)"
& $docker exec -it keycloak $kc config credentials --server http://localhost:8080 --realm master --user admin
if ($LASTEXITCODE -ne 0) { throw "Connexion a Keycloak refusee." }

$existing = & $docker exec keycloak $kc get clients -r campus-fix -q clientId=campusfix-frontend --fields clientId
if ("$existing" -match 'campusfix-frontend') {
    Write-Host "2. Client campusfix-frontend deja present."
} else {
    $client = @'
{
  "clientId": "campusfix-frontend",
  "publicClient": true,
  "standardFlowEnabled": true,
  "directAccessGrantsEnabled": false,
  "redirectUris": ["http://localhost:3000/*"],
  "webOrigins": ["http://localhost:3000"],
  "attributes": { "pkce.code.challenge.method": "S256", "post.logout.redirect.uris": "http://localhost:3000/*" },
  "protocolMappers": [{
    "name": "audience-campusfix-api",
    "protocol": "openid-connect",
    "protocolMapper": "oidc-audience-mapper",
    "config": { "included.custom.audience": "campusfix-api", "access.token.claim": "true", "id.token.claim": "false" }
  }]
}
'@
    $client | & $docker exec -i keycloak $kc create clients -r campus-fix -f -
    if ($LASTEXITCODE -ne 0) { throw "Creation du client impossible." }
    Write-Host "2. Client campusfix-frontend cree."
}

$accounts = @(
    @{ name = 'admin.test';    role = 'ADMIN';    first = 'Admin';    last = 'Test' },
    @{ name = 'etudiant.test'; role = 'ETUDIANT'; first = 'Etudiant'; last = 'Test' }
)
foreach ($a in $accounts) {
    $found = & $docker exec keycloak $kc get users -r campus-fix -q "username=$($a.name)" -q exact=true --fields username
    if ("$found" -notmatch [regex]::Escape($a.name)) {
        & $docker exec keycloak $kc create users -r campus-fix -s "username=$($a.name)" -s enabled=true -s emailVerified=true -s "email=$($a.name)@campusfix.test" -s "firstName=$($a.first)" -s "lastName=$($a.last)"
        if ($LASTEXITCODE -ne 0) { throw "Creation de $($a.name) impossible." }
    }
    & $docker exec keycloak $kc add-roles -r campus-fix --uusername $a.name --rolename $a.role
    Write-Host "3. Choisissez un mot de passe de test pour $($a.name) (role $($a.role))"
    & $docker exec -it keycloak $kc set-password -r campus-fix --username $a.name
    if ($LASTEXITCODE -ne 0) { throw "Mot de passe de $($a.name) non defini." }
}
Write-Host "Termine. Ouvrez http://localhost:3000"
