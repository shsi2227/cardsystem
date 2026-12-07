# ---------- 前端构建 ----------
FROM node:20-alpine AS web
WORKDIR /web
COPY frontend/package.json ./
RUN npm install --registry=https://registry.npmmirror.com
COPY frontend/ ./
RUN npm run build

# ---------- 后端构建 ----------
FROM maven:3.9-eclipse-temurin-17 AS server
WORKDIR /build
COPY backend/pom.xml ./
RUN mvn -q -B dependency:go-offline
COPY backend/ ./
COPY --from=web /web/dist ./src/main/resources/static
RUN mvn -q -B -DskipTests package

# ---------- 运行镜像 ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai \
    APP_UPLOAD_DIR=/app/uploads \
    SPRING_DATASOURCE_URL=jdbc:mysql://mysql:3306/goods?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai \
    SPRING_DATASOURCE_USERNAME=goods \
    SPRING_DATASOURCE_PASSWORD=change_me
COPY --from=server /build/target/goods-server.jar /app/app.jar
EXPOSE 8080
VOLUME ["/app/uploads", "/app/data"]
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
