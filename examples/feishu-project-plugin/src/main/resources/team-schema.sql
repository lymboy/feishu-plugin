CREATE TABLE IF NOT EXISTS team_worklog (
    id UUID PRIMARY KEY,
    project_key VARCHAR(120) NOT NULL,
    type_key VARCHAR(120) NOT NULL,
    item_id BIGINT NOT NULL,
    author_key VARCHAR(160) NOT NULL,
    work_date DATE NOT NULL,
    minutes INTEGER NOT NULL CHECK (minutes BETWEEN 1 AND 1440),
    summary VARCHAR(300) NOT NULL,
    state VARCHAR(16) NOT NULL CHECK (state IN ('DRAFT', 'SUBMITTED', 'APPROVED', 'REJECTED')),
    submitted_at TIMESTAMP WITH TIME ZONE,
    reviewer_key VARCHAR(160),
    review_note VARCHAR(300),
    reviewed_at TIMESTAMP WITH TIME ZONE
);

CREATE INDEX IF NOT EXISTS team_worklog_period
    ON team_worklog (project_key, type_key, item_id, work_date);
