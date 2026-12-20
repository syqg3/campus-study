# syntax=docker/dockerfile:1
# 阶段一：使用 Maven + JDK 17 离线编译并打包可执行 fat jar
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

# 先只复制 pom.xml 单独解析依赖，源码变动时可复用依赖缓存层
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src
RUN mvn -B -q -DskipTests package \
    && cp target/campus-study-*.jar /build/app.jar

# 阶段二：仅携带 JRE 17 运行时，显著缩小最终镜像体积
FROM eclipse-temurin:17-jre-alpine
ENV TZ=Asia/Shanghai \
    LANG=C.UTF-8 \
    JAVA_OPTS="-XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=25.0 -Duser.timezone=Asia/Shanghai -Dfile.encoding=UTF-8"

WORKDIR /app

# 时区数据 + 非 root 运行账号 + 上传目录
RUN apk add --no-cache tzdata \
    && addgroup -S app && adduser -S -G app app \
    && mkdir -p /app/uploads \
    && chown -R app:app /app

COPY --from=build --chown=app:app /build/app.jar ./app.jar

USER app
EXPOSE 8080
VOLUME ["/app/uploads"]

# 容器内无桌面环境，关闭自动打开浏览器；后端不引入 Actuator，用登录接口探测进程存活
ENV UI_AUTO_OPEN=false
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=5 \
    CMD wget -q -O /dev/null --header='Content-Type: application/json' --post-data='{}' http://127.0.0.1:8080/api/auth/login || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
