FROM maven:4.0.0-rc-4-eclipse-temurin-21 AS builder
WORKDIR /workspace

ARG SERVICE_DIR

COPY .m2-local /root/.m2/repository

COPY ${SERVICE_DIR} ./${SERVICE_DIR}
RUN mvn -f ${SERVICE_DIR}/pom.xml clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

ARG SERVICE_DIR
COPY --from=builder /workspace/${SERVICE_DIR}/target/*.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]