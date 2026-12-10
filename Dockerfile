# ---- build ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
COPY tv1-catalog/pom.xml                tv1-catalog/
COPY tv4-commerce/pom.xml               tv4-commerce/
COPY tv5-platform/contract/pom.xml      tv5-platform/contract/
COPY tv5-platform/identity/pom.xml      tv5-platform/identity/
COPY tv5-platform/app/pom.xml           tv5-platform/app/
COPY tv1-catalog/src                    tv1-catalog/src
COPY tv4-commerce/src                   tv4-commerce/src
COPY tv5-platform/contract/src          tv5-platform/contract/src
COPY tv5-platform/identity/src          tv5-platform/identity/src
COPY tv5-platform/app/src               tv5-platform/app/src
# Tests run in CI (they need Docker); the image build only packages.
RUN --mount=type=cache,target=/root/.m2 mvn -B -ntp -DskipTests package

# ---- run ----
FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 appuser
WORKDIR /app
COPY --from=build /workspace/tv5-platform/app/target/onetechphone.jar app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
