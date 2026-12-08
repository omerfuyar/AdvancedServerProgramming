DROP TABLE IF EXISTS refresh_token;
DROP TABLE IF EXISTS review;
DROP TABLE IF EXISTS plugin;
DROP TABLE IF EXISTS app_user;

CREATE TABLE app_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(20) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(20) NOT NULL,
    CONSTRAINT uq_app_user_username UNIQUE (username)
);

CREATE TABLE plugin (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    author VARCHAR(100) NOT NULL,
    description VARCHAR(300),
    type VARCHAR(20) NOT NULL,
    released_on DATE NOT NULL,
    deprecated BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_plugin_name UNIQUE (name),
    CONSTRAINT chk_plugin_type CHECK (type IN ('WIDGET', 'PANEL', 'LAUNCHER', 'SERVICE'))
);

CREATE TABLE review (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    plugin_id BIGINT NOT NULL,
    owner_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL,
    rating INT NOT NULL,
    comment VARCHAR(1000),
    CONSTRAINT fk_review_plugin FOREIGN KEY (plugin_id) REFERENCES plugin (id),
    CONSTRAINT fk_review_owner FOREIGN KEY (owner_id) REFERENCES app_user (id),
    CONSTRAINT uq_review_plugin_owner UNIQUE (plugin_id, owner_id),
    CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 10)
);

CREATE TABLE refresh_token (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    token_hash VARCHAR(64) NOT NULL,
    user_id BIGINT NOT NULL,
    expires_at DATETIME NOT NULL,
    CONSTRAINT uq_refresh_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_token_user FOREIGN KEY (user_id) REFERENCES app_user (id)
);

-- mina1234
INSERT INTO app_user (username, password_hash, role)
VALUES ('mina', '$2a$10$ix/.xals1cT5fBy84xYGd./rBgU.YjsOFZ0hS649iIxeUqTiiOLzK', 'USER');
-- omar1234
INSERT INTO app_user (username, password_hash, role)
VALUES ('omar', '$2a$10$onWQt0PZDzEQM7QXfCOwIe8jD5ixW1ZH2pMmXqN9TOjB0qki0yNd2', 'USER');
-- admin1234
INSERT INTO app_user (username, password_hash, role)
VALUES ('admin', '$2a$10$UQJ.C/3fccTCO0E0ztgfxeYEzsY2zwJ74tDbeLo6mzAfmARnmbYGC', 'ADMIN');

-- Bookmarks       LAUNCHER  has reviews       -> P5 answers 409
INSERT INTO plugin (name, author, description, type, released_on, deprecated)
VALUES ('Bookmarks', 'aposiken', 'Open saved links and folders from the launcher.',
        'LAUNCHER', '2026-03-14', FALSE);
-- Daily Wallpaper SERVICE
INSERT INTO plugin (name, author, description, type, released_on, deprecated)
VALUES ('Daily Wallpaper', 'AnimeFan3131', 'Sets a new wallpaper every day from an online feed.',
        'SERVICE', '2026-05-02', FALSE);
-- Example         WIDGET    has no reviews    -> P5 answers 204, mina's C1 answers 201
INSERT INTO plugin (name, author, description, type, released_on, deprecated)
VALUES ('Example', 'HooLeeSheet', 'A minimal bar widget that shows how to write a plugin.',
        'WIDGET', '2026-01-20', FALSE);
-- Upbeat          PANEL     deprecated        -> Rule A answers 409 on C1 and C5
INSERT INTO plugin (name, author, description, type, released_on, deprecated)
VALUES ('Upbeat', 'LinusTorvaldsHimself','A music player panel with playback controls.',
        'PANEL', '2025-09-08', TRUE);

-- 6 reviews: mina (1) owns 1-3, omar (2) owns 4-6, each on a different plugin.
-- Upbeat's reviews were written before it was deprecated; editing them shows Rule A on C5.
-- mina reviewing Bookmarks again shows the duplicate 409.
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (1, 1, '2026-10-06 10:00:00', 9, 'Fast and simple, I use it every day.');
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (2, 1, '2026-10-08 18:30:00', 7, NULL);
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (4, 1, '2025-10-01 21:15:00', 2, 'Crashes whenever the player is closed while a song is playing.');
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (1, 2, '2026-10-07 09:45:00', 6, 'Works, but the folder view could be clearer.');
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (2, 2, '2026-10-09 12:00:00', 10, 'Beautiful pictures every morning.');
INSERT INTO review (plugin_id, owner_id, created_at, rating, comment)
VALUES (4, 2, '2025-11-12 16:20:00', 5, NULL);
