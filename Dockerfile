FROM maven:3.9-eclipse-temurin-21 AS derleme
WORKDIR /kaynak
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
RUN mvn -B -ntp package

FROM eclipse-temurin:21-jre-jammy
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system --gid 10401 kahve \
    && useradd --system --uid 10401 --gid kahve kahve
WORKDIR /uygulama
COPY --from=derleme /kaynak/target/kahve-fali-1.0.0.jar /uygulama/kahve-fali.jar
USER 10401:10401
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/uygulama/kahve-fali.jar"]
