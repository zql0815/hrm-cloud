#!/bin/bash
# Codespaces 创建时执行：构建双端 jar（仅一次）
cd "$(dirname "$0")/../HRM_Sys" || exit 1
mvn -q -DskipTests package
echo "BUILD_DONE rc=$?"
bash "$(dirname "$0")/cloud-demo-start.sh"