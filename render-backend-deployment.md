# Render Backend Deployment

Panduan ini menyiapkan deployment backend Spring Boot untuk project CoWorkly ke Render.

## Status Saat Ini

Workspace saat ini belum memiliki folder backend Spring Boot. File `render.yaml` sudah disiapkan sebagai Render Blueprint untuk backend yang nanti berada di:

```text
backend/
```

Blueprint tersebut menggunakan Docker karena Java/Spring Boot bukan native runtime utama Render. Render mendukung Docker untuk bahasa/framework seperti Java.

## Struktur Backend yang Diharapkan

```text
backend/
|-- Dockerfile
|-- pom.xml
|-- src/
`-- ...
```

## Dockerfile Spring Boot yang Direkomendasikan

Gunakan contoh berikut ketika backend Spring Boot sudah dibuat:

```dockerfile
FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY . .
RUN ./mvnw clean package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
```

Jika project memakai Gradle, build command di Dockerfile perlu diganti menjadi:

```dockerfile
RUN ./gradlew clean bootJar -x test
```

## Render Blueprint

File yang dipakai:

```text
render.yaml
```

Konfigurasi utama:

- Service type: `web`
- Runtime: `docker`
- Region: `singapore`
- Docker context: `backend`
- Health check: `/actuator/health`
- Auto deploy: setiap commit ke branch yang terhubung
- Kafka disabled untuk deployment awal dengan `KAFKA_ENABLED=false`

## Environment Variables di Render

Render akan meminta value untuk variable berikut karena diset `sync: false`:

```env
SPRING_DATASOURCE_URL=
SPRING_DATASOURCE_USERNAME=
SPRING_DATASOURCE_PASSWORD=
```

Jika memakai Supabase PostgreSQL, format datasource Spring Boot biasanya:

```env
SPRING_DATASOURCE_URL=jdbc:postgresql://HOST:PORT/postgres?sslmode=require
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=YOUR_SUPABASE_PASSWORD
```

Redis belum dibutuhkan untuk backend foundation. Tambahkan Redis production nanti saat masuk bagian availability/cache.

## Spring Boot Production Notes

Pastikan backend membaca port dari environment variable Render:

```properties
server.port=${PORT:8080}
```

Tambahkan Actuator untuk health check:

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

Expose endpoint health:

```properties
management.endpoints.web.exposure.include=health
management.endpoint.health.probes.enabled=true
```

## Langkah Deploy di Render

1. Push repo ke GitHub atau GitLab.
2. Buka Render Dashboard.
3. Pilih `New +` lalu `Blueprint`.
4. Hubungkan repository project ini.
5. Render akan membaca `render.yaml`.
6. Isi environment variables yang diminta.
7. Klik apply/deploy.
8. Setelah deploy selesai, cek endpoint:

```text
https://coworkly-backend.onrender.com/actuator/health
```

Nama domain bisa berbeda mengikuti nama service yang diberikan Render.

## Checklist Sebelum Deploy Backend

- Backend Spring Boot sudah ada di folder `backend`.
- `backend/Dockerfile` sudah tersedia.
- `server.port=${PORT:8080}` sudah diset.
- Actuator health endpoint aktif.
- Database production sudah tersedia.
- Environment variables sudah lengkap.
- Kafka bisa dimatikan dengan `KAFKA_ENABLED=false`.
- Redis production tersedia atau dibuat optional untuk fase awal.
