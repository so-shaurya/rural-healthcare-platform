ALTER TABLE encounters ADD COLUMN created_by_user_id UUID REFERENCES users(id);
CREATE INDEX idx_encounters_created_by_user_id ON encounters(created_by_user_id);
