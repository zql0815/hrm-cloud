#!/bin/bash
# Codespaces 每次启动执行：写跨端地址覆盖 + 起双端服务
# 环境变量 DB_URL/DB_USERNAME/DB_PASSWORD/REDIS_* /MAIL_PASSWORD/DOUBAO_API_KEY/JWT_SECRET
# 由 Codespaces 用户级 secrets 注入，不进仓库
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
DOMAIN="${GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN:-app.github.dev}"
CB="https://${CODESPACE_NAME}-28080.${DOMAIN}"
AB="https://${CODESPACE_NAME}-28081.${DOMAIN}"
mkdir -p "$ROOT/run/client/public/js" "$ROOT/run/admin/public/js"
cat > "$ROOT/run/client/public/js/sitecfg.js" <<EOF
window.HRM = window.HRM || {};
window.HRM.adminBase = "$AB";
window.HRM.clientBase = "$CB";
window.HRM.adminPort = 443;
window.HRM.clientPort = 443;
EOF
cp "$ROOT/run/client/public/js/sitecfg.js" "$ROOT/run/admin/public/js/sitecfg.js"
cd "$ROOT/run/client" && PORT=28080 setsid nohup java -Xms128m -Xmx512m -jar "$ROOT/HRM_Sys/hrm-client/target/hrm-client-1.0-SNAPSHOT.jar" > "$ROOT/run/client.log" 2>&1 < /dev/null &
cd "$ROOT/run/admin" && PORT=28081 setsid nohup java -Xms128m -Xmx512m -jar "$ROOT/HRM_Sys/hrm-admin/target/hrm-admin-1.0-SNAPSHOT.jar" > "$ROOT/run/admin.log" 2>&1 < /dev/null &
sleep 40
curl -s -m 10 -o /dev/null -w 'client=%{http_code}\n' http://127.0.0.1:28080/pages/login.html
curl -s -m 10 -o /dev/null -w 'admin=%{http_code}\n' http://127.0.0.1:28081/pages/login.html
echo "CLIENT_URL=$CB"
echo "ADMIN_URL=$AB"