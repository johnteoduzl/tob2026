CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- 1. Users & Age-Level Access Matrix
CREATE TABLE app_users (
                           user_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                           username VARCHAR(50) UNIQUE NOT NULL,
                           password_hash VARCHAR(255) NOT NULL,
                           full_name VARCHAR(100) NOT NULL,
                           role VARCHAR(20) NOT NULL CHECK (role IN ('ADMIN', 'TEACHER')),
                           allowed_age_levels VARCHAR(255) NOT NULL DEFAULT '', -- Comma-separated: e.g. '4-5,6-9'
                           is_active BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Student Roster
CREATE TABLE students (
                          student_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                          child_name VARCHAR(120) NOT NULL,
                          parent_name VARCHAR(120) NOT NULL,
                          parent_contact VARCHAR(40) NOT NULL,
                          is_member BOOLEAN NOT NULL DEFAULT TRUE,
                          church_name VARCHAR(120) NOT NULL,
                          age_level VARCHAR(10) NOT NULL CHECK (age_level IN ('4-5', '6-9', '10-11', '12-13', '14-19')),
                          tshirt_size VARCHAR(10) NOT NULL CHECK (tshirt_size IN ('S', 'M', 'L', 'XL', 'XXL', 'XXXL')),
                          created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_students_age_level ON students(age_level);

-- 3. Monday-to-Friday Event Weeks
CREATE TABLE event_weeks (
                             week_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                             title VARCHAR(100) NOT NULL,
                             monday_date DATE NOT NULL UNIQUE,
                             is_active BOOLEAN NOT NULL DEFAULT TRUE,
                             created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 4. Monday-to-Friday Attendance Records
CREATE TABLE attendance_records (
                                    record_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                                    week_id UUID NOT NULL REFERENCES event_weeks(week_id) ON DELETE CASCADE,
                                    student_id UUID NOT NULL REFERENCES students(student_id) ON DELETE CASCADE,
                                    day_of_week VARCHAR(3) NOT NULL CHECK (day_of_week IN ('MON', 'TUE', 'WED', 'THU', 'FRI')),
                                    status VARCHAR(15) NOT NULL CHECK (status IN ('PRESENT', 'ABSENT')),
                                    marked_by UUID REFERENCES app_users(user_id),
                                    marked_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                    CONSTRAINT uq_student_week_day UNIQUE (week_id, student_id, day_of_week)
);

CREATE INDEX idx_attendance_week_day ON attendance_records(week_id, day_of_week);