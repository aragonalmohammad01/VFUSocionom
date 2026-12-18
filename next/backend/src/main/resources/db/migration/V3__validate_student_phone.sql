-- Enforce the format for new writes while keeping existing profile data.
ALTER TABLE student_profiles
    ADD CONSTRAINT student_profiles_phone_format CHECK (
        char_length(phone_number) <= 80
        AND btrim(phone_number) ~ '^([+]?[0-9]+([ -][0-9]+)*)?$'
    ) NOT VALID;
