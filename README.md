# Cashflow (Spring Boot + Vaadin + JDBC + AI) - Praktikum 6 PBO 2026

## Jalankan (Windows PowerShell)
1. Salin `.env.example` -> `.env`, isi `DB_*`, `ROOT_*`, `OPENAI_*`
2. Buat database PostgreSQL sesuai `DB_DATABASE`
3. `.\mvnw.cmd spring-boot:run` -> http://localhost:8080 (Linux/macOS: `./mvnw spring-boot:run`)

## Test + coverage (Jacoco 100%, view & auth dikecualikan)
`.\mvnw.cmd clean verify` -> laporan: `target/site/jacoco/index.html`

## Build produksi (dipakai Jenkins)
`./mvnw -B clean verify -Pproduction`

## CI/CD
`Jenkinsfile` dan `sonar-project.properties` disalin apa adanya dari modul praktikum.

## Arsitektur
domain (entity, exception, port) <- usecase <- adapter (jdbc, ai, storage, presenter) <- framework (Vaadin view, auth)
Wiring ada di `config/AppConfig`.
