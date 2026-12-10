-- Supabase PostgreSQL Migration 002: TOEIC 990 Personalized Learning System
-- Extends 001_init.sql with TOEIC Learning Profile, Diagnostic & Practice Attempts,
-- 6-Category Mistake Notebook, Resumable 200-Q Mock Sessions, Study Progress & Plans.

ALTER TABLE profiles
    ADD COLUMN IF NOT EXISTS target_toeic_score INTEGER NOT NULL DEFAULT 900 CHECK (target_toeic_score BETWEEN 300 AND 990),
    ADD COLUMN IF NOT EXISTS current_stage TEXT NOT NULL DEFAULT 'foundation' CHECK (current_stage IN ('foundation', 'intermediate', 'advanced', 'mastery')),
    ADD COLUMN IF NOT EXISTS estimated_listening INTEGER NOT NULL DEFAULT 225,
    ADD COLUMN IF NOT EXISTS estimated_reading INTEGER NOT NULL DEFAULT 225,
    ADD COLUMN IF NOT EXISTS diagnostic_completed BOOLEAN NOT NULL DEFAULT FALSE;

CREATE TABLE IF NOT EXISTS toeic_attempts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    question_id TEXT NOT NULL,
    part TEXT NOT NULL CHECK (part IN ('1', '2', '3', '4', '5', '6', '7')),
    difficulty TEXT NOT NULL CHECK (difficulty IN ('400', '600', '800')),
    skill_tag TEXT NOT NULL DEFAULT '',
    selected_answer INTEGER NOT NULL,
    is_correct BOOLEAN NOT NULL,
    time_spent_ms BIGINT NOT NULL DEFAULT 0,
    error_category TEXT CHECK (error_category IN ('VOCABULARY', 'GRAMMAR', 'LISTENING_SOUND', 'PARAPHRASING', 'DISTRACTOR', 'TIME_PRESSURE')),
    session_id TEXT NOT NULL,
    session_mode TEXT NOT NULL CHECK (session_mode IN ('diagnostic', 'practice', 'mock_test', 'mistake_review')),
    idempotency_key TEXT UNIQUE NOT NULL,
    attempted_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS mistake_notebook (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    question_id TEXT NOT NULL,
    part TEXT NOT NULL,
    skill_tag TEXT NOT NULL,
    last_selected_answer INTEGER NOT NULL,
    error_category TEXT NOT NULL CHECK (error_category IN ('VOCABULARY', 'GRAMMAR', 'LISTENING_SOUND', 'PARAPHRASING', 'DISTRACTOR', 'TIME_PRESSURE')),
    wrong_count INTEGER NOT NULL DEFAULT 1,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    notes TEXT NOT NULL DEFAULT '',
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (user_id, question_id)
);

CREATE TABLE IF NOT EXISTS mock_test_sessions (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    mode TEXT NOT NULL CHECK (mode IN ('diagnostic_28', 'mini_reading_50', 'full_mock_200')),
    status TEXT NOT NULL CHECK (status IN ('in_progress', 'completed', 'abandoned')),
    question_ids_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    answers_json JSONB NOT NULL DEFAULT '{}'::jsonb,
    current_index INTEGER NOT NULL DEFAULT 0,
    time_remaining_sec INTEGER NOT NULL DEFAULT 7200,
    listening_correct INTEGER NOT NULL DEFAULT 0,
    listening_total INTEGER NOT NULL DEFAULT 0,
    reading_correct INTEGER NOT NULL DEFAULT 0,
    reading_total INTEGER NOT NULL DEFAULT 0,
    estimated_listening_score INTEGER NOT NULL DEFAULT 0,
    estimated_reading_score INTEGER NOT NULL DEFAULT 0,
    estimated_total_score INTEGER NOT NULL DEFAULT 0,
    started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS study_progress (
    user_id UUID NOT NULL REFERENCES auth.users(id) ON DELETE CASCADE,
    skill TEXT NOT NULL,
    accuracy DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    avg_time_ms BIGINT NOT NULL DEFAULT 0,
    learning_level TEXT NOT NULL DEFAULT 'foundation',
    attempts_count INTEGER NOT NULL DEFAULT 0,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (user_id, skill)
);

CREATE TABLE IF NOT EXISTS study_plans (
    user_id UUID PRIMARY KEY REFERENCES auth.users(id) ON DELETE CASCADE,
    stage TEXT NOT NULL DEFAULT 'foundation',
    focus_parts JSONB NOT NULL DEFAULT '[]'::jsonb,
    daily_missions_json JSONB NOT NULL DEFAULT '[]'::jsonb,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_toeic_attempts_user_part ON toeic_attempts(user_id, part, attempted_at DESC);
CREATE INDEX IF NOT EXISTS idx_mistake_notebook_user_cat ON mistake_notebook(user_id, error_category, resolved);
CREATE INDEX IF NOT EXISTS idx_mock_sessions_user_status ON mock_test_sessions(user_id, status, updated_at DESC);

ALTER TABLE toeic_attempts ENABLE ROW LEVEL SECURITY;
ALTER TABLE mistake_notebook ENABLE ROW LEVEL SECURITY;
ALTER TABLE mock_test_sessions ENABLE ROW LEVEL SECURITY;
ALTER TABLE study_progress ENABLE ROW LEVEL SECURITY;
ALTER TABLE study_plans ENABLE ROW LEVEL SECURITY;

CREATE POLICY "Users manage own toeic attempts" ON toeic_attempts FOR ALL USING (auth.uid() = user_id);
CREATE POLICY "Users manage own mistake notebook" ON mistake_notebook FOR ALL USING (auth.uid() = user_id);
CREATE POLICY "Users manage own mock sessions" ON mock_test_sessions FOR ALL USING (auth.uid() = user_id);
CREATE POLICY "Users manage own study progress" ON study_progress FOR ALL USING (auth.uid() = user_id);
CREATE POLICY "Users manage own study plans" ON study_plans FOR ALL USING (auth.uid() = user_id);
