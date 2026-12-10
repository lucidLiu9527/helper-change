# 后端 + 文档站构建环境：BuildService 会在容器内执行 pnpm docs:build，
# 因此镜像同时需要 JRE 17 与 Node 20/pnpm
FROM node:20-bookworm-slim

RUN apt-get update \
 && apt-get install -y --no-install-recommends openjdk-17-jre-headless \
 && rm -rf /var/lib/apt/lists/*

WORKDIR /app

COPY target/helper-change-0.0.1-SNAPSHOT.jar app.jar

# 文档站工程：预装依赖，容器内构建无需联网
COPY helper/package.json helper/pnpm-lock.yaml ./helper/
RUN npm install -g pnpm && cd helper && pnpm install --frozen-lockfile
COPY helper/ ./helper/

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
