FROM eclipse-temurin:25-jdk-alpine AS builder
WORKDIR /app
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B
COPY src/ src/
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S cazka && adduser -S cazka -G cazka
COPY --from=builder /app/target/session-service-*.jar app.jar
USER cazka
EXPOSE 8087
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
