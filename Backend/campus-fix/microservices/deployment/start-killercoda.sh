#!/usr/bin/env bash
set -euo pipefail

script_directory=$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)
backend_directory=$(cd -- "$script_directory/../.." && pwd)
repository_directory=$(cd -- "$backend_directory/../.." && pwd)

if [[ ! -r /etc/killercoda/host ]]; then
  printf 'Lancer ce script dans le terminal Killercoda, depuis le depot clone.\n' >&2
  exit 1
fi
public_url() {
  local address
  address=$(sed "s/PORT/$1/g" /etc/killercoda/host | tr -d '\r\n')
  case "$address" in
    http://*|https://*) ;;
    *) address="https://$address" ;;
  esac
  printf '%s' "${address%/}"
}
FRONTEND_PUBLIC_URL=$(public_url 3000)
GATEWAY_PUBLIC_URL=$(public_url 8089)
KEYCLOAK_PUBLIC_URL=$(public_url 8180)
export FRONTEND_PUBLIC_URL GATEWAY_PUBLIC_URL KEYCLOAK_PUBLIC_URL
export CAMPUS_WEB_BIND_ADDRESS=0.0.0.0
export KEYCLOAK_PROXY_HEADERS=xforwarded

if [[ ! -f "$backend_directory/.env" ]]; then
  cp "$backend_directory/.env.example" "$backend_directory/.env"
fi
compose=(docker compose --project-directory "$backend_directory" -f "$backend_directory/docker-compose.yml" --env-file "$backend_directory/.env")
"${compose[@]}" config --quiet

printf 'Compilation des microservices (sans tests)...\n'
docker run --rm --memory=1g \
  -e 'MAVEN_OPTS=-Xmx512m -XX:ActiveProcessorCount=2' \
  -v "$repository_directory:/workspace" \
  -v campus-fix-maven-cache:/root/.m2 \
  -w /workspace/Backend/campus-fix/microservices \
  maven:3.9-eclipse-temurin-21 bash -euc '
    for service in eureka user room-resource intervention maintenance lost-found event training-workshop GreenCampus Gateway; do
      mvn -B -q -f "$service/pom.xml" -Dmaven.test.skip=true package
    done
  '

"${compose[@]}" up -d --build
printf '\nLes donnees locales sont chargees automatiquement dans les bases vides.\n'
printf 'Application : %s\nSwagger : %s/swagger-ui.html\n' "$FRONTEND_PUBLIC_URL" "$GATEWAY_PUBLIC_URL"
printf 'Compte : admin-campus ; mot de passe : azerty\n'
printf 'Attendre la fin du demarrage des services avant de se connecter.\n'
