#!/usr/bin/env bash
set -euo pipefail

# Each database is imported only when it contains no rows. Existing data is retained.
for mapping in \
  user-db:campus_fix_user \
  intervention-db:campusfix_intervention \
  maintenance-db:maintenance \
  lost-found-db:lostfound_db \
  event-db:event_db \
  training-workshop-db:training_db \
  room-resource-db:room_resource_db; do
  host=${mapping%%:*}
  schema=${mapping#*:}
  mysql_command=(mysql --protocol=TCP --host="$host" --user=root --get-server-public-key --batch --skip-column-names)
  tables=$("${mysql_command[@]}" --execute="SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA='$schema' AND TABLE_TYPE='BASE TABLE'")
  populated=false
  while IFS= read -r table; do
    [[ -z "$table" ]] && continue
    if [[ ! "$table" =~ ^[a-zA-Z0-9_]+$ ]]; then
      printf 'Nom de table inattendu : %s\n' "$table" >&2
      exit 1
    fi
    row=$("${mysql_command[@]}" --execute="SELECT 1 FROM \`$schema\`.\`$table\` LIMIT 1")
    if [[ -n "$row" ]]; then populated=true; break; fi
  done <<< "$tables"
  if [[ "$populated" == true ]]; then
    printf '%s : donnees existantes conservees.\n' "$schema"
  else
    "${mysql_command[@]}" --default-character-set=utf8mb4 < "/seed/mysql/$schema.sql"
    printf '%s : copie locale importee.\n' "$schema"
  fi
done
