FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY tests ./tests
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/*.jar ./app.jar
COPY data ./data
EXPOSE 8080
ENV PORT=8080
CMD ["sh", "-c", "java -Dport=${PORT} -Ddata.dir=data -cp app.jar com.logismart.App"]
