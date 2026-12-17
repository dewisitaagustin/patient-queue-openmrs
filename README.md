# Patient Queue: Ekstensi Antrian Pasien untuk OpenMRS

[![CI](https://github.com/dewisitaagustin/patient-queue-openmrs/actions/workflows/ci.yml/badge.svg)](https://github.com/dewisitaagustin/patient-queue-openmrs/actions/workflows/ci.yml)

> Final Project Rekayasa Perangkat Lunak, Jurusan Teknik Elektro, Fakultas Teknik, Universitas Jenderal Soedirman.
> Studi kasus: OpenMRS Core & Custom Module Extension.

Patient Queue adalah layanan REST untuk mengatur **antrian pasien di poli/layanan** (pendaftaran, pemanggilan berdasarkan prioritas, dan pembaruan status). Pasien dirujuk dengan **UUID pasien OpenMRS** (`person.uuid`), sehingga layanan ini bisa dipasang berdampingan dengan OpenMRS tanpa mengubah tabel intinya.

## Anggota Tim

| Nama | NIM | Peran |
|---|---|---|
| Dewi Sita Agustin | H1A023100 | Ketua, Repository & CI/CD |
| Fadhilah Setyo Wibowo | H1A024076 | API Design, Docker & Broken Build Drill |
| Rizqi Hidayat | H1A021034 | Backend, Reverse Engineering & Refactoring |

## Fitur

- Mendaftarkan pasien ke antrian sebuah poli, dengan nomor antrian otomatis.
- Memanggil pasien berikutnya berdasarkan prioritas **EMERGENCY → ELDERLY → NORMAL**, lalu urutan datang.
- Mengubah status dengan aturan yang jelas: `WAITING → CALLED → DONE`, atau `CANCELLED`.
- Swagger UI interaktif di `/swagger-ui.html`.

## Arsitektur

```
Client (curl / Postman / Swagger UI)
        │  HTTP JSON
        ▼
┌──────────────────────── Docker Compose ────────────────────────┐
│  app (Spring Boot, port 8080)                                  │
│    QueueController ──implements──> QueueApi (generated)        │
│          │                                                     │
│    QueueService ──> QueueEntryRepository (Spring Data JPA)     │
│          │                         │  JDBC  (host: "db")       │
│          ▼                         ▼                           │
│                         db (MySQL 8.0, port 3307→3306)         │
│                         volume: db_data                        │
└────────────────────────────────────────────────────────────────┘
```

| Dokumen | Isi |
|---|---|
| [Reverse Engineering: Class Diagram](docs/reverse-engineering/service-diagram.puml) | `PatientService` → `PatientServiceImpl` → `PatientDAO` → `HibernatePatientDAO` |
| [Reverse Engineering: ERD](docs/reverse-engineering/database-erd.png) + [Analisis](docs/reverse-engineering/database-analysis.md) | `person`, `patient`, `encounter`, `obs`, `concept` (PK/FK, inheritance, EAV) |
| [Forward Engineering: Desain Fitur](docs/forward-engineering/feature-design.puml) | Class diagram Patient Queue |
| [Forward Engineering: Kontrak API](docs/forward-engineering/openapi.yaml) | OpenAPI 3.0 (API-First, sumber generate `QueueApi`) |
| [Refactoring](docs/refactoring/README.md) | [Before](docs/refactoring/before.puml) / [After](docs/refactoring/after.puml) `callNextPatient()` |

**Tech stack:** Java 17, Spring Boot 3.3, Spring Data JPA, MySQL 8.0, OpenAPI Generator, springdoc (Swagger UI), JUnit 5 + Mockito, Docker, GitHub Actions.

## How to Run with Docker

**Prasyarat:** Docker Desktop sudah terpasang dan sedang berjalan.

1. Clone repository:
   ```bash
   git clone https://github.com/dewisitaagustin/patient-queue-openmrs.git
   cd patient-queue-openmrs
   ```
2. (Opsional) Buat file `.env` dari contoh, lalu ganti password-nya:
   ```bash
   cp .env.example .env              # Mac/Linux
   Copy-Item .env.example .env       # Windows PowerShell
   ```
3. Jalankan aplikasi dan database dengan satu perintah:
   ```bash
   docker compose up -d
   ```
4. Cek kedua container sudah `Up` (tunggu ±1–2 menit pada build pertama):
   ```bash
   docker compose ps
   ```
5. Coba API:
   ```bash
   # Daftarkan pasien
   curl -X POST http://localhost:8080/api/v1/queue-entries \
     -H "Content-Type: application/json" \
     -d '{"patientUuid":"5946f880-b197-400b-9caa-a3c661d23041","patientName":"Budi Santoso","servicePoint":"POLI_UMUM","priority":"ELDERLY"}'

   # Lihat antrian
   curl http://localhost:8080/api/v1/queue-entries

   # Panggil pasien berikutnya
   curl -X POST http://localhost:8080/api/v1/service-points/POLI_UMUM/call-next
   ```
   Atau buka **http://localhost:8080/swagger-ui.html** di browser.
6. Menghentikan aplikasi:
   ```bash
   docker compose down        # data tetap tersimpan di volume
   docker compose down -v     # hapus juga datanya
   ```

## Endpoint

| Method | URL | Keterangan |
|---|---|---|
| `POST` | `/api/v1/queue-entries` | Daftarkan pasien ke antrian |
| `GET` | `/api/v1/queue-entries?status=&servicePoint=` | Lihat daftar antrian |
| `GET` | `/api/v1/queue-entries/{id}` | Detail satu antrian |
| `PATCH` | `/api/v1/queue-entries/{id}/status` | Ubah status |
| `POST` | `/api/v1/service-points/{servicePoint}/call-next` | Panggil pasien berikutnya |

## Menjalankan Test

Dengan Maven terpasang: `mvn test`

Tanpa memasang Java/Maven (cukup Docker):

```bash
docker run --rm -v "${PWD}:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B test
```

## Alur Kerja Tim (Git)

- `main` dilindungi oleh **Branch Protection**: wajib lewat Pull Request, minimal 1 approval, dan status check `build-and-test` harus lulus.
- Nama branch: `feat/...`, `fix/...`, `docs/...`, `refactor/...`, `ci/...`, `build/...`.
- Pesan commit mengikuti [Conventional Commits](https://www.conventionalcommits.org/), misalnya `feat: add call next patient endpoint`.
- Setiap PR menautkan Issue (`Closes #N`) dan di-review oleh anggota lain.

## CI/CD

Workflow [`.github/workflows/ci.yml`](.github/workflows/ci.yml):

1. **build-and-test**: berjalan di setiap push dan PR ke `main`. Isinya `mvn test`, lalu `docker build`.
2. **publish-image**: berjalan setelah merge ke `main`. Image di-push ke `ghcr.io/dewisitaagustin/patient-queue-openmrs` memakai `GITHUB_TOKEN`.

## Keamanan

File `.env` tidak pernah di-commit (lihat `.gitignore`). Nilai default di `docker-compose.yml` hanya untuk development lokal.
