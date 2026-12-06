-- =====================================================================
-- Skema Database: Aplikasi Reservasi Ruang Fakultas Teknik
-- Kompatibel MySQL 8.x / MariaDB 10.x
-- Jalankan: mysql -u root -p < sql/schema.sql
-- =====================================================================

DROP DATABASE IF EXISTS reservasi_ft;
CREATE DATABASE reservasi_ft CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE reservasi_ft;

-- ---------------------------------------------------------------------
-- 1. users : akun pemohon (mahasiswa/ormawa/dosen) dan admin fakultas
--    password disimpan sebagai hash SHA-256 (hex 64 karakter)
-- ---------------------------------------------------------------------
CREATE TABLE users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash CHAR(64)     NOT NULL,
    full_name     VARCHAR(100) NOT NULL,
    role          ENUM('USER','ADMIN') NOT NULL DEFAULT 'USER',
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 2. rooms : daftar ruang yang bisa dipinjam
-- ---------------------------------------------------------------------
CREATE TABLE rooms (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    code      VARCHAR(20)  NOT NULL UNIQUE,
    name      VARCHAR(100) NOT NULL,
    building  VARCHAR(100) NOT NULL,
    capacity  INT          NOT NULL
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 3. recurring_schedules : jadwal kuliah rutin per semester
--    day_of_week mengikuti ISO-8601: 1 = Senin ... 7 = Minggu
-- ---------------------------------------------------------------------
CREATE TABLE recurring_schedules (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    room_id      INT          NOT NULL,
    day_of_week  TINYINT      NOT NULL,
    start_time   TIME         NOT NULL,
    end_time     TIME         NOT NULL,
    course_name  VARCHAR(100) NOT NULL,
    lecturer     VARCHAR(100) NOT NULL,
    valid_from   DATE         NOT NULL,
    valid_until  DATE         NOT NULL,
    CONSTRAINT fk_rs_room FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE,
    CONSTRAINT chk_rs_time CHECK (start_time < end_time),
    CONSTRAINT chk_rs_day  CHECK (day_of_week BETWEEN 1 AND 7),
    INDEX idx_rs_room_day (room_id, day_of_week)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------------
-- 4. bookings : pengajuan peminjaman ruang
-- ---------------------------------------------------------------------
CREATE TABLE bookings (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    user_id       INT          NOT NULL,
    room_id       INT          NOT NULL,
    booking_date  DATE         NOT NULL,
    start_time    TIME         NOT NULL,
    end_time      TIME         NOT NULL,
    activity      VARCHAR(150) NOT NULL,
    participants  INT          NOT NULL DEFAULT 1,
    status        ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'PENDING',
    admin_note    VARCHAR(255) NULL,
    decided_by    INT          NULL,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    decided_at    TIMESTAMP    NULL,
    CONSTRAINT fk_bk_user  FOREIGN KEY (user_id)    REFERENCES users(id),
    CONSTRAINT fk_bk_room  FOREIGN KEY (room_id)    REFERENCES rooms(id),
    CONSTRAINT fk_bk_admin FOREIGN KEY (decided_by) REFERENCES users(id),
    CONSTRAINT chk_bk_time CHECK (start_time < end_time),
    INDEX idx_bk_room_date_status (room_id, booking_date, status)
) ENGINE=InnoDB;

-- =====================================================================
-- DATA AWAL (SEED)
-- Password: admin -> admin123 | user lain -> user123
-- =====================================================================
INSERT INTO users (username, password_hash, full_name, role) VALUES
('admin',      SHA2('admin123', 256), 'Bagian Umum Fakultas Teknik', 'ADMIN'),
('admin2',     SHA2('admin123', 256), 'Kasubag Akademik FT',         'ADMIN'),
('budi',       SHA2('user123',  256), 'Budi Santoso (HMIF)',         'USER'),
('siti',       SHA2('user123',  256), 'Siti Rahma (BEM FT)',         'USER'),
('andi',       SHA2('user123',  256), 'Andi Pratama (UKM Robotik)',  'USER');

INSERT INTO rooms (code, name, building, capacity) VALUES
('FT-A101', 'Ruang Kelas A101',        'Gedung A Lt.1', 40),
('FT-A102', 'Ruang Kelas A102',        'Gedung A Lt.1', 40),
('FT-B201', 'Lab Komputer Dasar',      'Gedung B Lt.2', 35),
('FT-B202', 'Lab Jaringan Komputer',   'Gedung B Lt.2', 30),
('FT-AULA', 'Aula Fakultas Teknik',    'Gedung C Lt.3', 200),
('FT-SEM1', 'Ruang Seminar 1',         'Gedung C Lt.2', 60);

-- Jadwal kuliah rutin (rentang berlaku dibuat lebar agar demo selalu jalan)
INSERT INTO recurring_schedules (room_id, day_of_week, start_time, end_time, course_name, lecturer, valid_from, valid_until) VALUES
(1, 1, '07:30', '10:00', 'Pemrograman Internet (B)',      'Dosen Prognet',        '2025-01-01', '2030-12-31'),
(1, 1, '10:15', '12:45', 'Basis Data (A)',                'Dosen Basis Data',     '2025-01-01', '2030-12-31'),
(1, 3, '13:00', '15:30', 'Rekayasa Perangkat Lunak',      'Dosen RPL',            '2025-01-01', '2030-12-31'),
(2, 2, '07:30', '10:00', 'Matematika Diskrit',            'Dosen Matdis',         '2025-01-01', '2030-12-31'),
(2, 4, '10:15', '12:45', 'Sistem Operasi',                'Dosen SO',             '2025-01-01', '2030-12-31'),
(3, 1, '13:00', '15:30', 'Praktikum Algoritma',           'Asisten Lab',          '2025-01-01', '2030-12-31'),
(3, 5, '08:00', '10:30', 'Praktikum Pemrograman Web',     'Asisten Lab',          '2025-01-01', '2030-12-31'),
(4, 2, '13:00', '15:30', 'Praktikum Jaringan Komputer',   'Asisten Lab Jaringan', '2025-01-01', '2030-12-31'),
(4, 4, '07:30', '10:00', 'Keamanan Jaringan',             'Dosen Kamjar',         '2025-01-01', '2030-12-31'),
(6, 3, '08:00', '10:00', 'Kuliah Umum Kewirausahaan',     'Dosen Tamu',           '2025-01-01', '2030-12-31');
