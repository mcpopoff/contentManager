CREATE TABLE articles (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    author VARCHAR(255) NOT NULL,
    published_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE videos (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    url VARCHAR(1024) NOT NULL,
    duration_seconds INTEGER NOT NULL
);

CREATE TABLE podcasts (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL
);

CREATE TABLE episodes (
    id BIGSERIAL PRIMARY KEY,
    podcast_id BIGINT NOT NULL,
    episode_number INTEGER NOT NULL,
    title VARCHAR(255) NOT NULL,
    audio_url VARCHAR(1024) NOT NULL,
    duration_seconds INTEGER NOT NULL,
    CONSTRAINT fk_episodes_podcast FOREIGN KEY (podcast_id) REFERENCES podcasts (id) ON DELETE CASCADE
);

CREATE INDEX idx_episodes_podcast_id ON episodes (podcast_id);
