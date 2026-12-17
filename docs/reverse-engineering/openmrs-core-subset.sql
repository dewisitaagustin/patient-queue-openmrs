-- =====================================================================
-- Subset skema database OpenMRS (openmrs-core) untuk Reverse Engineering
--
-- Isinya tabel-tabel inti: person, patient, person_name, patient_identifier,
-- patient_identifier_type, location, users, visit, encounter, encounter_type,
-- concept, concept_name, concept_datatype, concept_class, obs.
--
-- Kolom yang ditulis adalah kolom penting saja (disederhanakan dari skema
-- Liquibase openmrs-core). Relasi PK/FK mengikuti skema aslinya.
--
-- Cara pakai: buka DBeaver -> koneksi ke MySQL Docker (localhost:3307, user root)
-- -> SQL Editor -> paste seluruh file ini -> Execute Script (Alt+X).
-- Lalu klik kanan database "openmrs_ref" -> View Diagram.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS openmrs_ref;
USE openmrs_ref;

-- ---------- PERSON: induk semua manusia di OpenMRS ----------
CREATE TABLE person (
  person_id           INT          NOT NULL AUTO_INCREMENT,
  gender              VARCHAR(50)  DEFAULT '',
  birthdate           DATE         DEFAULT NULL,
  birthdate_estimated BOOLEAN      NOT NULL DEFAULT FALSE,
  dead                BOOLEAN      NOT NULL DEFAULT FALSE,
  death_date          DATETIME     DEFAULT NULL,
  cause_of_death      INT          DEFAULT NULL,
  creator             INT          DEFAULT NULL,
  date_created        DATETIME     NOT NULL,
  changed_by          INT          DEFAULT NULL,
  date_changed        DATETIME     DEFAULT NULL,
  voided              BOOLEAN      NOT NULL DEFAULT FALSE,
  voided_by           INT          DEFAULT NULL,
  date_voided         DATETIME     DEFAULT NULL,
  void_reason         VARCHAR(255) DEFAULT NULL,
  uuid                CHAR(38)     NOT NULL,
  PRIMARY KEY (person_id),
  UNIQUE KEY person_uuid_index (uuid)
);

-- ---------- USERS: akun login, setiap user juga seorang person ----------
CREATE TABLE users (
  user_id      INT          NOT NULL AUTO_INCREMENT,
  person_id    INT          NOT NULL,
  system_id    VARCHAR(50)  NOT NULL DEFAULT '',
  username     VARCHAR(50)  DEFAULT NULL,
  creator      INT          DEFAULT NULL,
  date_created DATETIME     NOT NULL,
  retired      BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid         CHAR(38)     NOT NULL,
  PRIMARY KEY (user_id),
  UNIQUE KEY users_uuid_index (uuid),
  CONSTRAINT person_id_for_user FOREIGN KEY (person_id) REFERENCES person (person_id)
);

-- ---------- PATIENT: "subclass" dari person (inheritance) ----------
-- patient_id SEKALIGUS primary key DAN foreign key ke person.person_id
CREATE TABLE patient (
  patient_id     INT          NOT NULL,
  creator        INT          NOT NULL,
  date_created   DATETIME     NOT NULL,
  changed_by     INT          DEFAULT NULL,
  date_changed   DATETIME     DEFAULT NULL,
  voided         BOOLEAN      NOT NULL DEFAULT FALSE,
  voided_by      INT          DEFAULT NULL,
  date_voided    DATETIME     DEFAULT NULL,
  void_reason    VARCHAR(255) DEFAULT NULL,
  allergy_status VARCHAR(50)  NOT NULL DEFAULT 'Unknown',
  PRIMARY KEY (patient_id),
  CONSTRAINT person_id_for_patient FOREIGN KEY (patient_id) REFERENCES person (person_id),
  CONSTRAINT user_who_created_patient FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- PERSON_NAME: satu person bisa punya banyak nama ----------
CREATE TABLE person_name (
  person_name_id INT          NOT NULL AUTO_INCREMENT,
  preferred      BOOLEAN      NOT NULL DEFAULT FALSE,
  person_id      INT          NOT NULL,
  prefix         VARCHAR(50)  DEFAULT NULL,
  given_name     VARCHAR(50)  DEFAULT NULL,
  middle_name    VARCHAR(50)  DEFAULT NULL,
  family_name    VARCHAR(50)  DEFAULT NULL,
  creator        INT          NOT NULL,
  date_created   DATETIME     NOT NULL,
  voided         BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid           CHAR(38)     NOT NULL,
  PRIMARY KEY (person_name_id),
  UNIQUE KEY person_name_uuid_index (uuid),
  CONSTRAINT name_for_person FOREIGN KEY (person_id) REFERENCES person (person_id),
  CONSTRAINT user_who_made_name FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- LOCATION: lokasi fisik (klinik, poli, ruangan) ----------
CREATE TABLE location (
  location_id     INT          NOT NULL AUTO_INCREMENT,
  name            VARCHAR(255) NOT NULL DEFAULT '',
  description     VARCHAR(255) DEFAULT NULL,
  parent_location INT          DEFAULT NULL,
  creator         INT          NOT NULL,
  date_created    DATETIME     NOT NULL,
  retired         BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid            CHAR(38)     NOT NULL,
  PRIMARY KEY (location_id),
  UNIQUE KEY location_uuid_index (uuid),
  CONSTRAINT parent_location FOREIGN KEY (parent_location) REFERENCES location (location_id),
  CONSTRAINT user_who_created_location FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- PATIENT_IDENTIFIER_TYPE: jenis nomor identitas (No. RM, NIK) ----------
CREATE TABLE patient_identifier_type (
  patient_identifier_type_id INT          NOT NULL AUTO_INCREMENT,
  name                       VARCHAR(50)  NOT NULL DEFAULT '',
  description                TEXT,
  format                     VARCHAR(255) DEFAULT NULL,
  required                   BOOLEAN      NOT NULL DEFAULT FALSE,
  creator                    INT          NOT NULL,
  date_created               DATETIME     NOT NULL,
  retired                    BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid                       CHAR(38)     NOT NULL,
  PRIMARY KEY (patient_identifier_type_id),
  UNIQUE KEY patient_identifier_type_uuid_index (uuid),
  CONSTRAINT type_creator FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- PATIENT_IDENTIFIER: nomor identitas milik pasien ----------
CREATE TABLE patient_identifier (
  patient_identifier_id INT          NOT NULL AUTO_INCREMENT,
  patient_id            INT          NOT NULL,
  identifier            VARCHAR(50)  NOT NULL DEFAULT '',
  identifier_type       INT          NOT NULL,
  preferred             BOOLEAN      NOT NULL DEFAULT FALSE,
  location_id           INT          DEFAULT NULL,
  creator               INT          NOT NULL,
  date_created          DATETIME     NOT NULL,
  voided                BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid                  CHAR(38)     NOT NULL,
  PRIMARY KEY (patient_identifier_id),
  UNIQUE KEY patient_identifier_uuid_index (uuid),
  CONSTRAINT identifies_patient FOREIGN KEY (patient_id) REFERENCES patient (patient_id),
  CONSTRAINT defines_identifier_type FOREIGN KEY (identifier_type) REFERENCES patient_identifier_type (patient_identifier_type_id),
  CONSTRAINT patient_identifier_ibfk_2 FOREIGN KEY (location_id) REFERENCES location (location_id),
  CONSTRAINT identifier_creator FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- CONCEPT DICTIONARY: "kamus" semua istilah medis ----------
CREATE TABLE concept_datatype (
  concept_datatype_id INT          NOT NULL AUTO_INCREMENT,
  name                VARCHAR(255) NOT NULL DEFAULT '',
  hl7_abbreviation    VARCHAR(3)   DEFAULT NULL,
  uuid                CHAR(38)     NOT NULL,
  PRIMARY KEY (concept_datatype_id),
  UNIQUE KEY concept_datatype_uuid_index (uuid)
);

CREATE TABLE concept_class (
  concept_class_id INT          NOT NULL AUTO_INCREMENT,
  name             VARCHAR(255) NOT NULL DEFAULT '',
  description      VARCHAR(255) DEFAULT NULL,
  uuid             CHAR(38)     NOT NULL,
  PRIMARY KEY (concept_class_id),
  UNIQUE KEY concept_class_uuid_index (uuid)
);

CREATE TABLE concept (
  concept_id   INT          NOT NULL AUTO_INCREMENT,
  retired      BOOLEAN      NOT NULL DEFAULT FALSE,
  short_name   VARCHAR(255) DEFAULT NULL,
  datatype_id  INT          NOT NULL DEFAULT 0,
  class_id     INT          NOT NULL DEFAULT 0,
  is_set       BOOLEAN      NOT NULL DEFAULT FALSE,
  creator      INT          NOT NULL,
  date_created DATETIME     NOT NULL,
  uuid         CHAR(38)     NOT NULL,
  PRIMARY KEY (concept_id),
  UNIQUE KEY concept_uuid_index (uuid),
  CONSTRAINT concept_datatypes FOREIGN KEY (datatype_id) REFERENCES concept_datatype (concept_datatype_id),
  CONSTRAINT concept_classes FOREIGN KEY (class_id) REFERENCES concept_class (concept_class_id),
  CONSTRAINT concept_creator FOREIGN KEY (creator) REFERENCES users (user_id)
);

CREATE TABLE concept_name (
  concept_name_id   INT          NOT NULL AUTO_INCREMENT,
  concept_id        INT          DEFAULT NULL,
  name              VARCHAR(255) NOT NULL DEFAULT '',
  locale            VARCHAR(50)  NOT NULL DEFAULT '',
  locale_preferred  BOOLEAN      DEFAULT FALSE,
  concept_name_type VARCHAR(50)  DEFAULT NULL,
  creator           INT          NOT NULL,
  date_created      DATETIME     NOT NULL,
  voided            BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid              CHAR(38)     NOT NULL,
  PRIMARY KEY (concept_name_id),
  UNIQUE KEY concept_name_uuid_index (uuid),
  CONSTRAINT name_for_concept FOREIGN KEY (concept_id) REFERENCES concept (concept_id),
  CONSTRAINT user_who_created_name FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- VISIT & ENCOUNTER: kunjungan dan pertemuan klinis ----------
CREATE TABLE visit (
  visit_id      INT       NOT NULL AUTO_INCREMENT,
  patient_id    INT       NOT NULL,
  visit_type_id INT       NOT NULL,
  date_started  DATETIME  NOT NULL,
  date_stopped  DATETIME  DEFAULT NULL,
  location_id   INT       DEFAULT NULL,
  creator       INT       NOT NULL,
  date_created  DATETIME  NOT NULL,
  voided        BOOLEAN   NOT NULL DEFAULT FALSE,
  uuid          CHAR(38)  NOT NULL,
  PRIMARY KEY (visit_id),
  UNIQUE KEY visit_uuid_index (uuid),
  CONSTRAINT visit_patient_fk FOREIGN KEY (patient_id) REFERENCES patient (patient_id),
  CONSTRAINT visit_location_fk FOREIGN KEY (location_id) REFERENCES location (location_id),
  CONSTRAINT visit_creator_fk FOREIGN KEY (creator) REFERENCES users (user_id)
);

CREATE TABLE encounter_type (
  encounter_type_id INT          NOT NULL AUTO_INCREMENT,
  name              VARCHAR(50)  NOT NULL DEFAULT '',
  description       TEXT,
  creator           INT          NOT NULL,
  date_created      DATETIME     NOT NULL,
  retired           BOOLEAN      NOT NULL DEFAULT FALSE,
  uuid              CHAR(38)     NOT NULL,
  PRIMARY KEY (encounter_type_id),
  UNIQUE KEY encounter_type_uuid_index (uuid),
  CONSTRAINT user_who_created_type FOREIGN KEY (creator) REFERENCES users (user_id)
);

CREATE TABLE encounter (
  encounter_id       INT       NOT NULL AUTO_INCREMENT,
  encounter_type     INT       NOT NULL,
  patient_id         INT       NOT NULL DEFAULT 0,
  location_id        INT       DEFAULT NULL,
  form_id            INT       DEFAULT NULL,
  encounter_datetime DATETIME  NOT NULL,
  visit_id           INT       DEFAULT NULL,
  creator            INT       NOT NULL DEFAULT 0,
  date_created       DATETIME  NOT NULL,
  voided             BOOLEAN   NOT NULL DEFAULT FALSE,
  uuid               CHAR(38)  NOT NULL,
  PRIMARY KEY (encounter_id),
  UNIQUE KEY encounter_uuid_index (uuid),
  CONSTRAINT encounter_patient FOREIGN KEY (patient_id) REFERENCES patient (patient_id),
  CONSTRAINT encounter_type_id FOREIGN KEY (encounter_type) REFERENCES encounter_type (encounter_type_id),
  CONSTRAINT encounter_location FOREIGN KEY (location_id) REFERENCES location (location_id),
  CONSTRAINT encounter_visit_id_fk FOREIGN KEY (visit_id) REFERENCES visit (visit_id),
  CONSTRAINT encounter_creator FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- OBS: pola EAV (Entity-Attribute-Value) ----------
-- Entity    = person_id (+ encounter_id)
-- Attribute = concept_id  (mis. "Suhu tubuh", "Tekanan darah sistolik")
-- Value     = salah satu kolom value_* sesuai tipe data concept
CREATE TABLE obs (
  obs_id          INT       NOT NULL AUTO_INCREMENT,
  person_id       INT       NOT NULL,
  concept_id      INT       NOT NULL DEFAULT 0,
  encounter_id    INT       DEFAULT NULL,
  order_id        INT       DEFAULT NULL,
  obs_datetime    DATETIME  NOT NULL,
  location_id     INT       DEFAULT NULL,
  obs_group_id    INT       DEFAULT NULL,
  value_coded     INT       DEFAULT NULL,
  value_datetime  DATETIME  DEFAULT NULL,
  value_numeric   DOUBLE    DEFAULT NULL,
  value_text      TEXT,
  value_complex   VARCHAR(1000) DEFAULT NULL,
  comments        VARCHAR(255)  DEFAULT NULL,
  status          VARCHAR(16)   NOT NULL DEFAULT 'FINAL',
  creator         INT       NOT NULL DEFAULT 0,
  date_created    DATETIME  NOT NULL,
  voided          BOOLEAN   NOT NULL DEFAULT FALSE,
  uuid            CHAR(38)  NOT NULL,
  PRIMARY KEY (obs_id),
  UNIQUE KEY obs_uuid_index (uuid),
  CONSTRAINT person_obs FOREIGN KEY (person_id) REFERENCES person (person_id),
  CONSTRAINT obs_concept FOREIGN KEY (concept_id) REFERENCES concept (concept_id),
  CONSTRAINT encounter_observations FOREIGN KEY (encounter_id) REFERENCES encounter (encounter_id),
  CONSTRAINT obs_location FOREIGN KEY (location_id) REFERENCES location (location_id),
  CONSTRAINT obs_grouping_id FOREIGN KEY (obs_group_id) REFERENCES obs (obs_id),
  CONSTRAINT answer_concept FOREIGN KEY (value_coded) REFERENCES concept (concept_id),
  CONSTRAINT obs_enterer FOREIGN KEY (creator) REFERENCES users (user_id)
);

-- ---------- Kolom audit person -> users (dibuat terakhir karena saling merujuk) ----------
ALTER TABLE person
  ADD CONSTRAINT user_who_created_person FOREIGN KEY (creator) REFERENCES users (user_id),
  ADD CONSTRAINT person_died_because FOREIGN KEY (cause_of_death) REFERENCES concept (concept_id);
