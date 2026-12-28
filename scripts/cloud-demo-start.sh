#!/bin/bash
# Codespaces 每次启动执行：起双端服务 + cloudflared 公网隧道 + 写跨端地址
# 环境变量 DB_URL/DB_USERNAME/DB_PASSWORD/REDIS_* /MAIL_PASSWORD/DOUBAO_API_KEY/JWT_SECRET
# 由 Codespaces 用户级 secrets 注入，不进仓库
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
mkdir -p "$ROOT/run/client/public/js" "$ROOT/run/admin/public/js" "$ROOT/run/bin"
# codespace secrets 值为 base64，解码后导出（非交互 shell 不会自动注入）
for k in DB_URL DB_USERNAME DB_PASSWORD REDIS_HOST REDIS_PORT REDIS_PASSWORD REDIS_SSL MAIL_PASSWORD DOUBAO_API_KEY JWT_SECRET; do
  v=$(grep "^$k=" /workspaces/.codespaces/shared/.env-secrets 2>/dev/null | head -1 | cut -d= -f2-)
  [ -n "$v" ] && export "$k=$(printf %s "$v" | base64 -d)"
done
# 1) 起双端
cd "$ROOT/run/client" && PORT=28080 setsid nohup java -Xms128m -Xmx512m -jar "$ROOT/HRM_Sys/hrm-client/target/hrm-client-1.0-SNAPSHOT.jar" > "$ROOT/run/client.log" 2>&1 < /dev/null &
cd "$ROOT/run/admin" && PORT=28081 setsid nohup java -Xms128m -Xmx512m -jar "$ROOT/HRM_Sys/hrm-admin/target/hrm-admin-1.0-SNAPSHOT.jar" > "$ROOT/run/admin.log" 2>&1 < /dev/null &
# 2) cloudflared（codespace 出站不受限）
CF="$ROOT/run/bin/cloudflared"
if [ ! -x "$CF" ]; then
  curl -sL -m 120 -o "$CF" 'https://github.com/cloudflare/cloudflared/releases/download/2026.12.2/cloudflared-linux-amd64' && chmod +x "$CF"
fi
cd "$ROOT/run" && setsid nohup "$CF" tunnel --no-autoupdate --url http://127.0.0.1:28080 > "$ROOT/run/tunnel_client.log" 2>&1 < /dev/null &
cd "$ROOT/run" && setsid nohup "$CF" tunnel --no-autoupdate --url http://127.0.0.1:28081 > "$ROOT/run/tunnel_admin.log" 2>&1 < /dev/null &
# 3) 等隧道地址出现，写跨端覆盖配置
CB=''; AB=''
for i in $(seq 1 30); do
  CB=$(grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' "$ROOT/run/tunnel_client.log" | head -1)
  AB=$(grep -o 'https://[a-z0-9-]*\.trycloudflare\.com' "$ROOT/run/tunnel_admin.log" | head -1)
  [ -n "$CB" ] && [ -n "$AB" ] && break
  sleep 3
done
cat > "$ROOT/run/client/public/js/sitecfg.js" <<EOF
window.HRM = window.HRM || {};
window.HRM.adminBase = "$AB";
window.HRM.clientBase = "$CB";
window.HRM.adminPort = 443;
window.HRM.clientPort = 443;
EOF
cp "$ROOT/run/client/public/js/sitecfg.js" "$ROOT/run/admin/public/js/sitecfg.js"
for d in client admin; do
  printf '%s' '<!DOCTYPE html><html><head><meta charset="utf-8"><meta http-equiv="refresh" content="0;url=/pages/login.html"><title>HRM</title></head><body><script>location.replace("/pages/login.html")</script></body></html>' > "$ROOT/run/$d/public/index.html"
done
printf 'CLIENT_URL=%s\nADMIN_URL=%s\n' "$CB" "$AB" > /tmp/hrm-urls.txt
sleep 30
curl -s -m 10 -o /dev/null -w 'client_local=%{http_code}\n' http://127.0.0.1:28080/pages/login.html
curl -s -m 10 -o /dev/null -w 'admin_local=%{http_code}\n' http://127.0.0.1:28081/pages/login.html
curl -s -m 15 -o /dev/null -w 'client_public=%{http_code}\n' "$CB/pages/login.html"
curl -s -m 15 -o /dev/null -w 'admin_public=%{http_code}\n' "$AB/pages/login.html"
cat /tmp/hrm-urls.txt
# 4) 保活心跳（防 TiDB 免费档空闲休眠，登录首请求不再等唤醒）
if ! pgrep -f "^bash $ROOT/scripts/keepalive.sh" > /dev/null; then
  setsid nohup bash "$ROOT/scripts/keepalive.sh" > "$ROOT/run/keepalive.log" 2>&1 < /dev/null &
fi
