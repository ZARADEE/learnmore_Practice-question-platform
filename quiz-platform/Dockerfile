# 构建阶段
FROM maven:3.9-eclipse-temurin-17 AS build

WORKDIR /app

# 复制pom.xml文件
COPY pom.xml .
COPY quiz-common/pom.xml quiz-common/
COPY quiz-auth/pom.xml quiz-auth/
COPY quiz-user/pom.xml quiz-user/
COPY quiz-course/pom.xml quiz-course/
COPY quiz-question/pom.xml quiz-question/
COPY quiz-practice/pom.xml quiz-practice/
COPY quiz-exam/pom.xml quiz-exam/
COPY quiz-analytics/pom.xml quiz-analytics/
COPY quiz-app/pom.xml quiz-app/

# 下载依赖
RUN mvn dependency:go-offline -B

# 复制源代码
COPY quiz-common/src quiz-common/src
COPY quiz-auth/src quiz-auth/src
COPY quiz-user/src quiz-user/src
COPY quiz-course/src quiz-course/src
COPY quiz-question/src quiz-question/src
COPY quiz-practice/src quiz-practice/src
COPY quiz-exam/src quiz-exam/src
COPY quiz-analytics/src quiz-analytics/src
COPY quiz-app/src quiz-app/src

# 构建项目
RUN mvn clean package -DskipTests -B

# 运行阶段
FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

RUN apk add --no-cache wget

# 复制构建好的jar包
COPY --from=build /app/quiz-app/target/*.jar app.jar

# 暴露端口
EXPOSE 8080

ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=200"

# 健康检查
HEALTHCHECK --interval=30s --timeout=3s --start-period=60s --retries=3 \
  CMD wget --no-verbose --tries=1 --spider http://localhost:8080/actuator/health || exit 1

# 启动应用
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
