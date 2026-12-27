FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -B -q dependency:go-offline
COPY src src
RUN ./mvnw -B -q package

FROM eclipse-temurin:25-jre-alpine
RUN adduser -S -H notiflow
USER notiflow
COPY --from=build /build/target/*.jar /app.jar
ARG COMMIT_SHA=unknown
ENV COMMIT_SHA=$COMMIT_SHA
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
