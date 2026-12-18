# 多阶段构建：构建阶段用 Maven + JDK17，运行阶段仅 JRE，镜像体积小
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
# 先拷贝 pom 单独下载依赖，利用 Docker 层缓存加速后续构建
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q clean package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai
COPY --from=build /build/target/school-history.jar /app/app.jar
EXPOSE 8080
# 兼容 Zeabur / Render 等平台注入的 PORT 环境变量，未注入时回退 8080；MaxRAMPercentage 防免费实例 OOM
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=70 -Duser.timezone=Asia/Shanghai -jar /app/app.jar --server.port=${PORT:-8080}"]
