-- ============================================================================
-- Optional Sample Seed Data for Medical Transcription Service System
-- Run this after schema.sql if you want pre-populated academic demo records.
-- ============================================================================

USE medical_transcription_db;

INSERT INTO doctors (name, email, phone, specialization, license_number, department)
VALUES
    ('Dr. Arun Kumar', 'arun.kumar@hospital.org', '9876543210', 'Cardiology', 'MED-TN-1001', 'Cardiology'),
    ('Dr. Meera Nair', 'meera.nair@hospital.org', '9876543211', 'Neurology', 'MED-TN-1002', 'Neurosciences'),
    ('Dr. Karthik Raja', 'karthik.raja@hospital.org', '9876543212', 'Orthopedics', 'MED-TN-1003', 'Orthopedic Surgery');

INSERT INTO transcriptionists (name, email, phone, employee_code, specialty_area, availability_status)
VALUES
    ('Anitha Devi', 'anitha.d@medtrans.org', '9123456780', 'TR-201', 'Cardiology & General Medicine', 'AVAILABLE'),
    ('Suresh Babu', 'suresh.b@medtrans.org', '9123456781', 'TR-202', 'Neurology & Radiology', 'AVAILABLE');

INSERT INTO audio_files (doctor_id, file_name, file_path, duration_seconds, recorded_date, status, notes)
VALUES
    (1, 'cardio_consult_001.wav', 'C:/dictations/2026/cardio_consult_001.wav', 245, '2026-12-08', 'QUEUED', 'Chest pain follow-up'),
    (2, 'neuro_eval_002.mp3', 'C:/dictations/2026/neuro_eval_002.mp3', 310, '2026-12-08', 'QUEUED', 'Migraine assessment');

INSERT INTO transcription_requests (audio_id, doctor_id, priority, request_notes, status)
VALUES
    (1, 1, 'HIGH', 'Urgent cardiology consultation note', 'PENDING'),
    (2, 2, 'NORMAL', 'Routine neurology outpatient review', 'PENDING');
