-- V4__study_groups_review_logs_and_stats.sql
-- 作用：引入学习批次与统计模型，并为 FSRS 学习流程提供审计/幂等能力（M4 核心）。
-- 包含：study_group、study_group_item、review_log、user_daily_stats，以及 user_settings.learn_ahead_minutes。
-- 关键约束：
--  - 每用户最多一个进行中批次（由生成列 active_flag + UNIQUE 约束实现）。
--  - review_log 使用 (user_id, request_id) 保证请求幂等；并发提交通过服务层对进行中 study_group 行加锁串行化。
ALTER TABLE user_settings
    ADD COLUMN learn_ahead_minutes INT NOT NULL DEFAULT 20 COMMENT 'learn-ahead window minutes',
    ADD COLUMN timezone_id VARCHAR(64) NOT NULL DEFAULT 'Asia/Shanghai' COMMENT 'user timezone id (IANA, e.g. Asia/Tokyo)',
    ADD COLUMN day_start_hour INT NOT NULL DEFAULT 4 COMMENT 'business day start hour (0~12, default 4)';


-- ------------------------------------------------------------
-- 表：study_group
-- 学习批次：一次学习会话的集合（NEW/REVIEW）；同一用户同一时刻仅允许一个 IN_PROGRESS。
-- ------------------------------------------------------------
CREATE TABLE study_group (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    user_id BIGINT NOT NULL,
    wordbook_id BIGINT NOT NULL,


    group_type VARCHAR(16) NOT NULL,


    group_size INT NOT NULL,


    status VARCHAR(16) NOT NULL DEFAULT 'IN_PROGRESS',


    active_flag TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'IN_PROGRESS' THEN 1 ELSE NULL END) STORED,


    total_count INT NOT NULL DEFAULT 0,
    done_count INT NOT NULL DEFAULT 0,

    started_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at DATETIME NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_group_user_status (user_id, status, started_at),
    INDEX idx_group_user_type (user_id, group_type, started_at),

    INDEX idx_group_user_status_created (user_id, status, created_at),


    UNIQUE KEY uk_group_user_active (user_id, active_flag),

    CONSTRAINT fk_group_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_group_wordbook FOREIGN KEY (wordbook_id) REFERENCES wordbook(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ------------------------------------------------------------
-- 表：study_group_item
-- 批次条目：批次内每个单词的推进状态；DONE 的语义为“该卡片毕业进入 REVIEW”。
-- ------------------------------------------------------------
CREATE TABLE study_group_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    group_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,


    order_no INT NOT NULL,


    item_status VARCHAR(16) NOT NULL DEFAULT 'PENDING',


    grade TINYINT NULL,
    reviewed_at DATETIME NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_group_word (group_id, word_id),
    INDEX idx_group_order (group_id, order_no),

    INDEX idx_group_item_status_order (group_id, item_status, order_no),

    INDEX idx_group_item_status_reviewed_order (group_id, item_status, reviewed_at, order_no),
    INDEX idx_group_item_status_word (group_id, item_status, word_id),
    INDEX idx_user_item_status (user_id, item_status, group_id),

    CONSTRAINT fk_item_group FOREIGN KEY (group_id) REFERENCES study_group(id),
    CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_item_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ------------------------------------------------------------
-- 表：review_log
-- 评分日志：请求幂等锁、审计记录、以及重放响应（response_json）。
-- ------------------------------------------------------------
CREATE TABLE review_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,


    group_id BIGINT NULL,


    request_id VARCHAR(64) NOT NULL,


    rating TINYINT NOT NULL,

    reviewed_at DATETIME NOT NULL,

    due_at_utc DATETIME NULL COMMENT 'scheduled due time in UTC (DATETIME=UTC semantics)',

    prev_status VARCHAR(16) NULL,
    next_status VARCHAR(16) NULL,


    card_json MEDIUMTEXT NULL,
    review_log_json MEDIUMTEXT NULL,
    response_json MEDIUMTEXT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_review_user_time (user_id, reviewed_at),
    INDEX idx_review_user_word_time (user_id, word_id, reviewed_at),
    UNIQUE KEY uk_review_user_request (user_id, request_id),
    INDEX idx_review_user_group_word_id (user_id, group_id, word_id, id),
    CONSTRAINT fk_review_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_review_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id),
    CONSTRAINT fk_review_group FOREIGN KEY (group_id) REFERENCES study_group(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


-- ------------------------------------------------------------
-- 表：user_daily_stats
-- 每日统计：按日汇总评分次数与完成量，用于 heatmap 与 summary。
-- ------------------------------------------------------------
CREATE TABLE user_daily_stats (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    user_id BIGINT NOT NULL,
    stat_date DATE NOT NULL,

    new_done INT NOT NULL DEFAULT 0,
    review_done INT NOT NULL DEFAULT 0,

    again_count INT NOT NULL DEFAULT 0,
    hard_count INT NOT NULL DEFAULT 0,
    good_count INT NOT NULL DEFAULT 0,
    easy_count INT NOT NULL DEFAULT 0,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_user_date (user_id, stat_date),
    INDEX idx_user_date (user_id, stat_date),

    CONSTRAINT fk_stats_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT IGNORE INTO sys_user (id, email, nickname, password_hash, status) VALUES
  (2, 'demo2@fsrs.local', 'demo2', '$2b$10$vQwQYOJ/gNbg1J6MhCxSUe9F7hXfZmgHo6YjuSJzj38NKGnWel6ei', 1),
  (3, 'demo3@fsrs.local', 'demo3', '$2b$10$kzEF9usTQLwvHOic.VZr2.attb/5cwuoL0G6lD4P5.B5jVt/GdWG.', 1);
INSERT IGNORE INTO user_settings (user_id, fsrs_enabled, learning_steps, relearning_steps)
VALUES
(2, 1, '10m,30m', '10m'),
(3, 1, '10m,30m', '10m');


INSERT IGNORE INTO study_group (id, user_id, wordbook_id, group_type, group_size, status, total_count, done_count, started_at)
VALUES
(1, 1, 1, 'NEW', 1, 'IN_PROGRESS', 1, 0, UTC_TIMESTAMP() - INTERVAL 5 MINUTE);

INSERT IGNORE INTO study_group_item
(group_id, user_id, word_id, order_no, item_status, grade, reviewed_at, created_at, updated_at)
SELECT
  1, 1, w.word_id, 1, 'PENDING', 3, UTC_TIMESTAMP() - INTERVAL 1 MINUTE, UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w
WHERE w.word = 'sample_word_010'
LIMIT 1;


INSERT IGNORE INTO study_group (id, user_id, wordbook_id, group_type, group_size, status, total_count, done_count, started_at)
VALUES
(2, 2, 1, 'REVIEW', 1, 'IN_PROGRESS', 1, 0, UTC_TIMESTAMP() - INTERVAL 5 MINUTE);

INSERT IGNORE INTO study_group_item
(group_id, user_id, word_id, order_no, item_status, grade, reviewed_at, created_at, updated_at)
SELECT
  2, 2, w.word_id, 1, 'PENDING', 1, UTC_TIMESTAMP() - INTERVAL 1 MINUTE, UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w
WHERE w.word = 'sample_word_020'
LIMIT 1;

INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', UTC_TIMESTAMP() - INTERVAL 2 HOUR, '{"cardId":100030,"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"2026-01-21T00:00:00Z","lastReview":"2026-01-20T00:00:00Z"}',
  NULL, 3, UTC_TIMESTAMP() - INTERVAL 2 DAY, UTC_TIMESTAMP() - INTERVAL 60 DAY, UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w
WHERE w.word = 'sample_word_030'
LIMIT 1;

INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', UTC_TIMESTAMP() - INTERVAL 1 HOUR, '{"cardId":100031,"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"2026-01-21T00:00:00Z","lastReview":"2026-01-20T00:00:00Z"}',
  NULL, 2, UTC_TIMESTAMP() - INTERVAL 3 DAY, UTC_TIMESTAMP() - INTERVAL 60 DAY, UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w
WHERE w.word = 'sample_word_031'
LIMIT 1;

INSERT IGNORE INTO user_word_state
(user_id, word_id, status, due_at, fsrs_state, note, last_grade, last_reviewed_at, learned_at, created_at, updated_at)
SELECT
  3, w.word_id, 'REVIEW', UTC_TIMESTAMP() - INTERVAL 30 MINUTE, '{"cardId":100032,"state":"REVIEW","step":null,"stability":5.0,"difficulty":5.0,"due":"2026-01-21T00:00:00Z","lastReview":"2026-01-20T00:00:00Z"}',
  NULL, 4, UTC_TIMESTAMP() - INTERVAL 4 DAY, UTC_TIMESTAMP() - INTERVAL 60 DAY, UTC_TIMESTAMP(), UTC_TIMESTAMP()
FROM dict_word w
WHERE w.word = 'sample_word_032'
LIMIT 1;



INSERT IGNORE INTO review_log
(user_id, word_id, group_id, request_id, rating, reviewed_at, prev_status, next_status, response_json)
SELECT
  2, w.word_id, 2, 'seed-req-1', 1, UTC_TIMESTAMP() - INTERVAL 1 MINUTE, 'RELEARNING', 'RELEARNING',
  CONCAT(
    '{\"wordId\":', w.word_id,
    ',\"rating\":1',
    ',\"prevStatus\":\"RELEARNING\"',
    ',\"nextStatus\":\"RELEARNING\"',
    ',\"dueAt\":\"', DATE_FORMAT(UTC_TIMESTAMP(), '%Y-%m-%dT%H:%i:%s'), '\"',
    ',\"group\":null}'
  )
FROM dict_word w
WHERE w.word = 'sample_word_020'
LIMIT 1;


INSERT IGNORE INTO user_daily_stats
(user_id, stat_date, new_done, review_done, again_count, hard_count, good_count, easy_count, created_at, updated_at)
VALUES
(1, UTC_DATE(), 1, 0, 0, 0, 1, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP()),
(2, UTC_DATE(), 0, 1, 1, 0, 0, 0, UTC_TIMESTAMP(), UTC_TIMESTAMP());
