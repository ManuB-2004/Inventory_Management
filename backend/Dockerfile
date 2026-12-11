
# Build stage
FROM eclipse-temurin:21-jdk AS build

WORKDIR /src

COPY backend/mysql-connector-j-8.0.33.jar ./lib/
COPY backend/MainServer.java .
COPY backend/db/DBConnection.java ./db/

RUN mkdir -p classes && \
    javac --add-modules jdk.httpserver \
    -cp "lib/mysql-connector-j-8.0.33.jar" \
    -d classes \
    MainServer.java db/DBConnection.java

# Runtime stage
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /src/classes ./classes
COPY --from=build /src/lib/mysql-connector-j-8.0.33.jar ./lib/
COPY images/ ./images/

ENV PORT=8080

EXPOSE 8080

CMD ["java", "--add-modules", "jdk.httpserver", "-cp", "classes:lib/mysql-connector-j-8.0.33.jar", "MainServer"]
