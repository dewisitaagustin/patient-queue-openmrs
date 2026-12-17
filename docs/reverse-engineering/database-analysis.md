# Analisis Database OpenMRS (Reverse Engineering)

> Gambar ERD: [`database-erd.png`](database-erd.png) (dibuat menggunakan MySQL Workbench 8.0 melalui Reverse Engineer pada skema `openmrs_ref` di MySQL Server lokal).
> Skema dibuat dari [`openmrs-core-subset.sql`](openmrs-core-subset.sql), yaitu subset tabel inti openmrs-core.

## 1. Tabel yang dianalisis

| Kelompok | Tabel | Fungsi |
|---|---|---|
| Identitas orang | `person`, `person_name` | Data dasar semua manusia (pasien, dokter, petugas) |
| Pasien | `patient`, `patient_identifier`, `patient_identifier_type` | Peran "pasien" dan nomor identitasnya (No. RM, NIK) |
| Pengguna | `users` | Akun login. Setiap user juga seorang `person` |
| Kunjungan | `visit`, `encounter`, `encounter_type`, `location` | Kapan dan di mana pasien dilayani |
| Kamus medis | `concept`, `concept_name`, `concept_datatype`, `concept_class` | Daftar semua istilah medis (pertanyaan dan jawaban) |
| Hasil pemeriksaan | `obs` | Nilai pengamatan klinis (suhu, tensi, diagnosis) |

## 2. Primary Key dan Foreign Key penting

| Tabel | Primary Key | Foreign Key | Merujuk ke |
|---|---|---|---|
| `patient` | `patient_id` | `patient_id` | `person.person_id` (PK sekaligus FK) |
| `person_name` | `person_name_id` | `person_id` | `person.person_id` (1 person : N nama) |
| `patient_identifier` | `patient_identifier_id` | `patient_id`, `identifier_type`, `location_id` | `patient`, `patient_identifier_type`, `location` |
| `users` | `user_id` | `person_id` | `person.person_id` |
| `encounter` | `encounter_id` | `patient_id`, `encounter_type`, `visit_id`, `location_id` | `patient`, `encounter_type`, `visit`, `location` |
| `obs` | `obs_id` | `person_id`, `concept_id`, `encounter_id`, `value_coded`, `obs_group_id` | `person`, `concept`, `encounter`, `concept`, `obs` (diri sendiri) |
| `concept` | `concept_id` | `datatype_id`, `class_id` | `concept_datatype`, `concept_class` |

Hampir semua tabel juga punya:

- **`uuid`** (UNIQUE). ID global yang dipakai REST API dan modul lain. Fitur Patient Queue kami juga menyimpan `patient_uuid`, bukan `patient_id`.
- **Kolom audit**: `creator`, `date_created`, `changed_by`, dan `date_changed` digunakan untuk mencatat pembuat, pengubah, serta waktu perubahan data. Pada skema subset ini, beberapa kolom seperti `creator` memiliki foreign key ke tabel `users`.
- **Soft delete**: `voided` dan `retired` digunakan untuk menonaktifkan data tanpa langsung menghapusnya secara fisik. Beberapa tabel juga memiliki `voided_by` dan `void_reason` untuk mencatat informasi penonaktifan data.

## 3. Pola Inheritance (pewarisan): `person` → `patient`

Di Java, `Patient extends Person`. Di database, ini diterjemahkan menjadi pola **table-per-subclass (joined)**:

- Data umum seperti gender dan tanggal lahir disimpan di `person`, sedangkan nama disimpan pada tabel `person_name` yang terhubung melalui `person_id`.
- Tabel `patient` hanya berisi data khusus pasien, dan **`patient.patient_id` = `person.person_id`**. Kolom itu sekaligus PK dan FK.
- Akibatnya, seorang dokter bisa ada di `person` tanpa ada di `patient`. Saat ia berobat, cukup tambahkan satu baris di `patient` dengan id yang sama, tanpa menduplikasi datanya.

```sql
-- Mengambil pasien beserta nama dan gender (JOIN karena data terpisah 3 tabel)
SELECT p.patient_id, pn.given_name, pn.family_name, pr.gender, pr.birthdate
FROM patient p
JOIN person pr       ON pr.person_id = p.patient_id
JOIN person_name pn  ON pn.person_id = pr.person_id AND pn.preferred = TRUE
WHERE p.voided = FALSE;
```

## 4. Pola EAV (Entity–Attribute–Value): tabel `obs`

OpenMRS tidak membuat kolom `suhu`, `tensi`, `berat_badan`, dan seterusnya. Semua hasil pemeriksaan disimpan sebagai **baris** di satu tabel `obs`:

| Bagian EAV | Kolom di `obs` | Contoh |
|---|---|---|
| **Entity** (siapa/kapan) | `person_id`, `encounter_id`, `obs_datetime` | Pasien #7, kunjungan #15 |
| **Attribute** (apa yang diukur) | `concept_id` → tabel `concept` | Concept 5088 = "Temperature (C)" |
| **Value** (nilainya) | `value_numeric` / `value_coded` / `value_text` / `value_datetime` | 38.5 |

Tipe kolom value mana yang dipakai ditentukan oleh `concept.datatype_id` (Numeric → `value_numeric`, Coded → `value_coded`, Text → `value_text`). `obs_group_id` (FK ke `obs` sendiri) mengelompokkan beberapa obs, misalnya sistolik dan diastolik dalam satu "Tekanan Darah".

```sql
-- Semua hasil pemeriksaan satu pasien, dibaca dari pola EAV
SELECT o.obs_datetime, cn.name AS pemeriksaan,
       COALESCE(CAST(o.value_numeric AS CHAR), o.value_text, cn_ans.name) AS nilai
FROM obs o
JOIN concept_name cn          ON cn.concept_id = o.concept_id AND cn.locale = 'en' AND cn.locale_preferred = TRUE
LEFT JOIN concept_name cn_ans ON cn_ans.concept_id = o.value_coded AND cn_ans.locale = 'en' AND cn_ans.locale_preferred = TRUE
WHERE o.person_id = 7 AND o.voided = FALSE
ORDER BY o.obs_datetime;
```

**Kelebihan EAV:** jenis pemeriksaan baru cukup ditambah sebagai `concept` baru, tanpa `ALTER TABLE`. Ini cocok untuk sistem kesehatan yang kebutuhannya berbeda-beda di tiap negara.

**Kekurangan EAV:** query jadi rumit (banyak JOIN dan pivot), validasi tipe data tidak dijaga database, dan tabel `obs` tumbuh sangat besar sehingga butuh indeks yang baik.

## 5. Kaitan dengan fitur Patient Queue

- Fitur Patient Queue tidak mengubah tabel inti OpenMRS. Tabel `queue_entry` berdiri sendiri pada database aplikasi dan menyimpan `patient_uuid` sebagai referensi konseptual terhadap `person.uuid` di OpenMRS. Tabel ini juga menyimpan nama pasien untuk kebutuhan antrean. Implementasi saat ini tidak menggunakan foreign key lintas database atau validasi langsung ke server OpenMRS.

- Kami meniru praktik OpenMRS: pemisahan Service / DAO (Repository), penggunaan UUID, dan status antrian yang tidak dihapus (CANCELLED, bukan DELETE).
