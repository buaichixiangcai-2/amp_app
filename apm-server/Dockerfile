# ============================================
# 多阶段构建：Maven 编译 → JRE 运行
# ============================================

# 阶段一：Maven 编译后端
FROM maven:3.9-eclipse-temurin-17 AS backend-build
WORKDIR /build
# 先复制 pom 文件，利用 Docker 缓存加速依赖下载
COPY pom.xml ./pom.xml
COPY apm-server/pom.xml ./apm-server/pom.xml
COPY apm-sdk/pom.xml ./apm-sdk/pom.xml
RUN mvn dependency:go-offline -B || true
# 复制源码并编译
COPY apm-server/src ./apm-server/src
COPY apm-sdk/src ./apm-sdk/src
RUN mvn clean package -pl apm-server -am -DskipTests -B

# 阶段二：运行
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=backend-build /build/apm-server/target/apm-server-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
