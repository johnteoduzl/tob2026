-- 1. Drop old age_level check constraint
ALTER TABLE students DROP CONSTRAINT IF EXISTS students_age_level_check;

-- 2. Map any legacy rows to the new default brackets (if data already exists)
UPDATE students SET age_level = '6-7'   WHERE age_level = '6-9';
UPDATE students SET age_level = '10'    WHERE age_level = '10-11';
UPDATE students SET age_level = '12'    WHERE age_level = '12-13';
UPDATE students SET age_level = '15-19' WHERE age_level = '14-19';

-- 3. Add updated 9-bracket check constraint
ALTER TABLE students
    ADD CONSTRAINT students_age_level_check
        CHECK (age_level IN ('4-5', '6-7', '8', '9', '10', '11', '12', '13-14', '15-19'));