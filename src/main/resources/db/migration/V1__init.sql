-- V1__init.sql
-- 作用：初始化认证与用户设置相关的基础表结构（M1/M2）。
-- 包含：sys_user（用户主体）、sys_email_code（邮箱验证码）、user_settings（用户学习/偏好配置）。
-- 说明：字段默认值用于保障新用户可直接使用；业务层仍会在必要时显式写入关键字段。
-- ------------------------------------------------------------
-- 表：sys_user
-- 用户主体表：用于登录鉴权。password_hash 采用 BCrypt。
-- ------------------------------------------------------------
CREATE TABLE sys_user (
                          id BIGINT PRIMARY KEY AUTO_INCREMENT,
                          email VARCHAR(255) NOT NULL,
                          nickname VARCHAR(50) NOT NULL,
                          password_hash VARCHAR(255) NOT NULL,

                          nickname_changed_at DATETIME NULL,

                          status TINYINT NOT NULL DEFAULT 1,
                          created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

                          UNIQUE KEY uk_user_email (email),
                          UNIQUE KEY uk_user_nickname (nickname)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ------------------------------------------------------------
-- 表：user_settings
-- 用户设置表：学习配置中心（词书、组大小、学习步、FSRS 参数、learn-ahead 等）。
-- ------------------------------------------------------------
CREATE TABLE user_settings (
                               id BIGINT PRIMARY KEY AUTO_INCREMENT,
                               user_id BIGINT NOT NULL,

                               group_size INT NOT NULL DEFAULT 20,
                               voice_preference VARCHAR(10) NOT NULL DEFAULT 'US',
                               learn_mode VARCHAR(10) NOT NULL DEFAULT 'CARD',
                               list_page_size INT NOT NULL DEFAULT 50,

                               created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

                               UNIQUE KEY uk_settings_user (user_id),
                               CONSTRAINT fk_settings_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ------------------------------------------------------------
-- 表：sys_email_code
-- 邮箱验证码：用于注册/重置密码等场景的短期校验。
-- ------------------------------------------------------------
CREATE TABLE sys_email_code (
                                id BIGINT PRIMARY KEY AUTO_INCREMENT,
                                email VARCHAR(255) NOT NULL,
                                purpose VARCHAR(20) NOT NULL,

                                code_hash VARCHAR(255) NOT NULL,
                                salt VARCHAR(50) NOT NULL,

                                expires_at DATETIME NOT NULL,
                                used_at DATETIME NULL,

                                request_ip VARCHAR(64) NULL,
                                request_ua VARCHAR(255) NULL,

                                created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                INDEX idx_email_purpose_created (email, purpose, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
