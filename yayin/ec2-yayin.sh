#!/usr/bin/env bash
set -euo pipefail
umask 077

project_dir=$1
release_dir=$2
commit=$3

for required in .env yayin/gizli/mysql-uygulama yayin/gizli/mysql-yonetici; do
  if [[ ! -s "$project_dir/$required" ]]; then
    printf 'Mevcut yayın ayarı bulunamadı: %s\n' "$required" >&2
    exit 1
  fi
done

ln -s "$project_dir/yayin/gizli" "$release_dir/yayin/gizli"
compose=(docker compose --project-name kahve-fali --env-file "$project_dir/.env" -f "$release_dir/compose.yaml")
"${compose[@]}" config --quiet
host=$("${compose[@]}" config --format json | jq -er '.services.gecit.environment.FAL_ALAN_ADI')
tls_dir=$("${compose[@]}" config --format json | jq -er '.services.gecit.volumes[] | select(.target == "/etc/letsencrypt") | .source')
if [[ ! -r "$tls_dir/live/$host/fullchain.pem" || ! -r "$tls_dir/live/$host/privkey.pem" ]]; then
  printf 'Mevcut HTTPS sertifikası bulunamadı: %s\n' "$host" >&2
  exit 1
fi

if [[ -n "$("${compose[@]}" ps -q veritabani)" ]]; then
  install -d -m 700 "$project_dir/ec2-yedekler"
  backup=$(mktemp "$project_dir/ec2-yedekler/$(date -u +%Y%m%dT%H%M%SZ)-$commit-XXXXXX.sql.gz")
  if ! "${compose[@]}" exec -T veritabani sh -c '
    MYSQL_PWD="$(cat /run/secrets/FAL_DB_PAROLA)" exec mysqldump \
      --single-transaction --hex-blob --no-tablespaces -u kahve_fali kahve_fali
  ' | gzip > "$backup" || ! gzip -t "$backup"; then
    rm -f -- "$backup"
    echo 'MySQL yedeği alınamadı. Dağıtım başlatılmadı.' >&2
    exit 1
  fi
fi

"${compose[@]}" up -d --build --wait --wait-timeout 240
"${compose[@]}" exec -T gecit nginx -t
curl --fail --silent --show-error --retry 3 --max-time 20 \
  --connect-to "$host:443:127.0.0.1:443" "https://$host/" --output /dev/null
ln -sfnT "$release_dir" "$project_dir/ec2-aktif"
printf 'Yayındaki commit: %s\nHTTPS doğrulandı: https://%s/\n' "$commit" "$host"
