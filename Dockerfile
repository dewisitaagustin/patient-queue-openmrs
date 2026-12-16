# =====================================================================
# Multi-stage build
#   Stage 1 (build)  : image besar berisi Maven + JDK untuk compile & package
#   Stage 2 (runtime): image kecil berisi JRE saja + file .jar hasil stage 1
# Hasilnya image akhir jauh lebih kecil karena Maven, source code,
# dan dependency build tidak ikut terbawa.
# =====================================================================

# ---------- Stage 1: build ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace

# 1) Salin pom.xml dulu lalu download dependency.
#    Layer ini di-cache Docker, jadi build berikutnya lebih cepat
#    selama pom.xml tidak berubah.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline || true

# 2) Salin kontrak OpenAPI (dibutuhkan openapi-generator) dan source code
COPY docs/forward-engineering/openapi.yaml docs/forward-engineering/openapi.yaml
COPY src ./src

# 3) Build .jar (test sudah dijalankan terpisah oleh CI: mvn test)
RUN mvn -B -DskipTests package

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:17-jre-alpine
WORKDIR /app

# Jalankan sebagai user biasa, bukan root (lebih aman)
RUN addgroup -S spring && adduser -S spring -G spring
USER spring:spring

COPY --from=build /workspace/target/patient-queue-1.0.0.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
