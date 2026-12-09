-- ============================================================================
-- Medical Transcription Service System - MySQL Database Schema
-- Student: PRAVEEN P | Register Number: 2117250020308
-- Subject: Object-Oriented Programming and Data Structures
-- ============================================================================

CREATE DATABASE IF NOT EXISTS medical_transcription_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE medical_transcription_db;

-- 1. Doctors Table
CREATE TABLE IF NOT EXISTS doctors (
    doctor_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    license_number VARCHAR(50) NOT NULL UNIQUE,
    department VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Transcriptionists Table
CREATE TABLE IF NOT EXISTS transcriptionists (
    transcriptionist_id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    phone VARCHAR(20) NOT NULL,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    specialty_area VARCHAR(100) NOT NULL,
    availability_status ENUM('AVAILABLE', 'BUSY', 'ON_LEAVE') NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Audio Files Table (stores metadata and file paths, not raw audio blobs)
CREATE TABLE IF NOT EXISTS audio_files (
    audio_id INT AUTO_INCREMENT PRIMARY KEY,
    doctor_id INT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500) NOT NULL,
    duration_seconds INT NOT NULL DEFAULT 0,
    recorded_date DATE NOT NULL,
    status ENUM('SUBMITTED', 'QUEUED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'SUBMITTED',
    notes VARCHAR(255),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audio_doctor
        FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
        ON DELETE CASCADE ON UPDATE CASCADE
);

-- 4. Transcription Requests Table (persists FIFO Queue state in MySQL)
CREATE TABLE IF NOT EXISTS transcription_requests (
    request_id INT AUTO_INCREMENT PRIMARY KEY,
    audio_id INT NOT NULL,
    doctor_id INT NOT NULL,
    transcriptionist_id INT NULL,
    priority VARCHAR(20) NOT NULL DEFAULT 'NORMAL',
    request_notes VARCHAR(255),
    status ENUM('PENDING', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'PENDING',
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    CONSTRAINT fk_request_audio
        FOREIGN KEY (audio_id) REFERENCES audio_files(audio_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_request_doctor
        FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_request_transcriptionist
        FOREIGN KEY (transcriptionist_id) REFERENCES transcriptionists(transcriptionist_id)
        ON DELETE SET NULL ON UPDATE CASCADE
);

-- 5. Medical Reports Table
CREATE TABLE IF NOT EXISTS medical_reports (
    report_id INT AUTO_INCREMENT PRIMARY KEY,
    request_id INT NULL UNIQUE,
    audio_id INT NOT NULL,
    doctor_id INT NOT NULL,
    transcriptionist_id INT NULL,
    patient_name VARCHAR(100) NOT NULL,
    patient_age INT NOT NULL,
    patient_gender VARCHAR(20) NOT NULL,
    diagnosis_summary VARCHAR(255) NOT NULL,
    transcription_content TEXT NOT NULL,
    report_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_report_request
        FOREIGN KEY (request_id) REFERENCES transcription_requests(request_id)
        ON DELETE SET NULL ON UPDATE CASCADE,
    CONSTRAINT fk_report_audio
        FOREIGN KEY (audio_id) REFERENCES audio_files(audio_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_report_doctor
        FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
        ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_report_transcriptionist
        FOREIGN KEY (transcriptionist_id) REFERENCES transcriptionists(transcriptionist_id)
        ON DELETE SET NULL ON UPDATE CASCADE
);
