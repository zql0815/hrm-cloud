#!/bin/bash
# Codespaces 创建时执行：装 maven（镜像可能不带）+ 构建双端 jar + 启动
cd "$(dirname "$0")/../HRM_Sys" || exit 1
which mvn || { sudo apt-get update -qq; sudo apt-get install -y -qq maven; }
mvn -q -DskipTests package
echo BUILD_RC=$?
bash "$(cd "$(dirname "$0")" && pwd)/cloud-demo-start.sh"
