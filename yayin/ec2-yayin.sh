#!/usr/bin/env bash
set -euo pipefail
umask 077

project_dir=$1
release_dir=$2
commit=$3
public_host=$4
jar="$project_dir/kahve-fali.jar"
service=kahve-fali.service
database=kahve-mysql
health=http://127.0.0.1:8080/actuator/health

systemctl is-active --quiet "$service"
[[ -s "$jar" && -s "$release_dir/kahve-fali.jar" ]]
unit_command=$(systemctl show "$service" --property=ExecStart --value)
[[ "$unit_command" == *"$jar"* ]]
curl -fsS --max-time 10 "$health" | jq -e '.status == "UP"' >/dev/null
nginx -t

schema_state() {
  docker exec "$database" sh -ec '
    query="SELECT installed_rank,script,checksum,success FROM flyway_schema_history ORDER BY installed_rank"
    MYSQL_PWD="$MYSQL_PASSWORD" exec mysql --batch --skip-column-names -u "$MYSQL_USER" "$MYSQL_DATABASE" -e "$query"
  '
}

if ! schema_before=$(schema_state); then
  echo 'Mevcut Flyway şeması okunamadı. Dağıtım başlatılmadı.' >&2
  exit 1
fi
install -d -m 700 "$project_dir/ec2-yedekler"
backup=$(mktemp "$project_dir/ec2-yedekler/$(date -u +%Y%m%dT%H%M%SZ)-$commit-XXXXXX.sql.gz")
if ! docker exec "$database" sh -ec '
  MYSQL_PWD="$MYSQL_PASSWORD" exec mysqldump --single-transaction --hex-blob --no-tablespaces -u "$MYSQL_USER" "$MYSQL_DATABASE"
' | gzip > "$backup" || ! gzip -t "$backup"; then
  rm -f -- "$backup"
  echo 'MySQL yedeği alınamadı. Dağıtım başlatılmadı.' >&2
  exit 1
fi

cp -a -- "$jar" "$release_dir/onceki.jar"
jar_tmp=$(mktemp "$project_dir/.kahve-fali.jar.XXXXXX")
trap 'rm -f -- "$jar_tmp"' EXIT
replace_jar() {
  cp -- "$1" "$jar_tmp"
  chown --reference="$release_dir/onceki.jar" "$jar_tmp"
  chmod --reference="$release_dir/onceki.jar" "$jar_tmp"
  mv -fT -- "$jar_tmp" "$jar"
}

wait_for_app() {
  for (( attempt=0; attempt<45; attempt++ )); do
    if curl -fsS --max-time 4 "$health" 2>/dev/null | jq -e '.status == "UP"' >/dev/null; then
      return 0
    fi
    sleep 3
  done
  return 1
}

https_check=(curl --fail --silent --show-error --retry 2 --max-time 12)
https_check+=(--connect-to "$public_host:443:127.0.0.1:443" "https://$public_host/" --output /dev/null)
replace_jar "$release_dir/kahve-fali.jar"
if systemctl restart "$service" && wait_for_app && "${https_check[@]}"; then
  ln -sfnT "$release_dir" "$project_dir/ec2-aktif"
  printf 'Yayındaki commit: %s\nHTTPS doğrulandı: https://%s/\n' "$commit" "$public_host"
  exit 0
fi

echo 'Yeni sürüm sağlık denetimini geçemedi.' >&2
if schema_after=$(schema_state) && [[ "$schema_before" == "$schema_after" ]]; then
  replace_jar "$release_dir/onceki.jar"
  if systemctl restart "$service" && wait_for_app; then
    echo 'Önceki uygulama sürümü yeniden çalışıyor.' >&2
  fi
else
  echo 'Flyway şemasında değişiklik var ya da şema sorgulanamadı. JAR ve MySQL yedeği sunucuda.' >&2
fi
exit 1
