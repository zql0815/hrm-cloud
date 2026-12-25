#!/bin/sh
# 容器启动脚本：上云时两端是不同域名，把公网地址写进覆盖版 sitecfg.js
# （Spring 的 static-locations 里 file:./public/ 优先于 jar 内静态资源）
set -e
mkdir -p /app/public/js
if [ -n "$HRM_ADMIN_BASE" ] && [ -n "$HRM_CLIENT_BASE" ]; then
  cat > /app/public/js/sitecfg.js <<EOF
window.HRM = window.HRM || {};
window.HRM.adminBase = "$HRM_ADMIN_BASE";
window.HRM.clientBase = "$HRM_CLIENT_BASE";
window.HRM.adminPort = 443;
window.HRM.clientPort = 443;
EOF
  echo "sitecfg.js overridden: admin=$HRM_ADMIN_BASE client=$HRM_CLIENT_BASE"
fi
exec java $JAVA_OPTS -jar /app/app.jar