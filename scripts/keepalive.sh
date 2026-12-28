#!/bin/bash
# TiDB/Redis 保活：每150秒打一次双端免登录DB读接口，防免费档空闲休眠/断连
while true; do
  curl -s -m 10 -o /dev/null http://127.0.0.1:28080/notice/published
  curl -s -m 10 -o /dev/null http://127.0.0.1:28081/notice/published
  sleep 150
done