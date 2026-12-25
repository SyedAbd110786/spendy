# SPENDY production image: builds the React frontend and the Spring Boot
# backend, embeds the built frontend inside the jar, and runs everything as
# one service. Designed for Render's free Docker runtime (512 MB).

# ---- Stage 1: build the React frontend -------------------------------------
FROM node:20-alpine AS frontend-build
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json* ./
RUN npm ci --no-audit --no-fund || npm install --no-audit --no-fund
COPY frontend/ .
RUN npm run build

# ---- Stage 2: build the Spring Boot jar with the frontend embedded ---------
FROM eclipse-temurin:21-jdk AS backend-build
WORKDIR /build
COPY backend/ .
COPY --from=frontend-build /build/dist ./src/main/resources/static
RUN chmod +x mvnw && ./mvnw -q -DskipTests package

# ---- Stage 3: lean runtime --------------------------------------------------
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=backend-build /build/target/spendy-backend-1.0.0.jar app.jar
EXPOSE 8080
# Render sets PORT for Docker services; Spring reads SERVER_PORT. Honor both,
# default to 8080 locally. Heap capped so the 512 MB free instance stays stable.
ENTRYPOINT ["sh", "-c", "java -XX:MaxRAMPercentage=70 -jar app.jar --server.port=${PORT:-8080} --spring.profiles.active=prod"]
