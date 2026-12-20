#!/bin/sh
# 容器启动时把 Swarm secrets 转成 Spring Boot 环境变量。
# 变量名与 application.yml 的 relaxed binding 对应：
#   jwt.secret / crypto.aes-key / crypto.hmac-key / spring.datasource.password /
#   spring.data.redis.password / iam.default-password
set -eu

export JWT_SECRET="$(cat /run/secrets/jwt_secret)"
export CRYPTO_AES_KEY="$(cat /run/secrets/crypto_aes_key)"
export HMAC_KEY="$(cat /run/secrets/hmac_key)"
export SPRING_DATASOURCE_PASSWORD="$(cat /run/secrets/db_app_password)"
export DB_PASSWORD="$(cat /run/secrets/db_app_password)"
export SPRING_DATA_REDIS_PASSWORD="$(cat /run/secrets/redis_password)"
export IAM_DEFAULT_PASSWORD="${IAM_DEFAULT_PASSWORD:-$(cat /run/secrets/iam_default_password)}"

# 满血模型（reactive）服务通过 APP_MAIN_CLASS 指定启动入口，复用同一镜像与 JAR
if [ -n "${APP_MAIN_CLASS:-}" ]; then
  exec java ${JAVA_OPTS:--Xms128m -Xmx256m -XX:MaxMetaspaceSize=192m -XX:+UseG1GC} \
    -XX:+ExitOnOutOfMemoryError -Dloader.main="${APP_MAIN_CLASS}" -cp /app/app.jar \
    org.springframework.boot.loader.launch.PropertiesLauncher
fi

exec java -Xms512m -Xmx768m -XX:MaxMetaspaceSize=192m -XX:+UseG1GC \
  -XX:+ExitOnOutOfMemoryError -jar /app/app.jar
