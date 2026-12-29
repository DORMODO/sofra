FROM node:24-bookworm-slim AS ui
WORKDIR /app
COPY frontend/package*.json ./frontend/
RUN npm ci --prefix frontend --no-audit --no-fund
COPY frontend/ ./frontend/
COPY live/ ./live/
RUN node live/export.mjs && cp -R "$(cat live/.output)" /public

FROM maven:3.9-eclipse-temurin-21 AS api
WORKDIR /app
COPY pom.xml ./
COPY src ./src
RUN mvn -B -ntp -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=api /app/target/restaurant-0.0.1-SNAPSHOT.jar /app/sofra.jar
COPY --from=ui /public/ /app/public/
USER 10001:10001
ENV SPRING_PROFILES_ACTIVE=render
EXPOSE 10000
ENTRYPOINT ["java","-Xmx200m","-XX:MaxMetaspaceSize=128m","-XX:ReservedCodeCacheSize=48m","-XX:+UseSerialGC","-XX:ActiveProcessorCount=2","-jar","sofra.jar"]
