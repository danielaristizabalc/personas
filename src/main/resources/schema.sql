CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255),
    email VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS user_bootcamp (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    bootcamp_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_user_bootcamp_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT uq_user_bootcamp UNIQUE (user_id, bootcamp_id)
);

CREATE INDEX IF NOT EXISTS idx_user_bootcamp_user_id ON user_bootcamp (user_id);
CREATE INDEX IF NOT EXISTS idx_user_bootcamp_bootcamp_id ON user_bootcamp (bootcamp_id);



