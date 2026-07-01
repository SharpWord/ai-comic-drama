-- 用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(64) NOT NULL UNIQUE,
    password VARCHAR(256) NOT NULL,
    nickname VARCHAR(64),
    avatar VARCHAR(512),
    text_api_key VARCHAR(256),
    image_api_key VARCHAR(256),
    video_api_key VARCHAR(256),
    text_provider VARCHAR(32) DEFAULT 'zhipu',
    text_base_url VARCHAR(512),
    text_model VARCHAR(64),
    image_provider VARCHAR(32) DEFAULT 'zhipu-img',
    image_model VARCHAR(64),
    video_provider VARCHAR(32) DEFAULT 'zhipu-video',
    video_model VARCHAR(64),
    deleted INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 为已有用户表添加api_key列
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS text_api_key VARCHAR(256);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS image_api_key VARCHAR(256);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS video_api_key VARCHAR(256);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS text_provider VARCHAR(32) DEFAULT 'zhipu';
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS text_base_url VARCHAR(512);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS text_model VARCHAR(64);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS image_provider VARCHAR(32) DEFAULT 'zhipu-img';
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS image_model VARCHAR(64);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS video_provider VARCHAR(32) DEFAULT 'zhipu-video';
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS video_model VARCHAR(64);

-- 项目表
CREATE TABLE IF NOT EXISTS project (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(256) NOT NULL,
    description TEXT,
    outline TEXT,
    style VARCHAR(64) DEFAULT 'japanese',
    status VARCHAR(32) DEFAULT 'DRAFT',
    cover_url VARCHAR(512),
    video_url VARCHAR(512),
    deleted INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 章节表
CREATE TABLE IF NOT EXISTS chapter (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    title VARCHAR(256) NOT NULL,
    description TEXT,
    chapter_order INT DEFAULT 1,
    status VARCHAR(32) DEFAULT 'DRAFT',
    video_url VARCHAR(512),
    deleted INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 分镜表
CREATE TABLE IF NOT EXISTS storyboard_scene (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    chapter_id BIGINT NOT NULL,
    scene_order INT DEFAULT 1,
    scene_description TEXT,
    character_name VARCHAR(128),
    dialogue TEXT,
    narration TEXT,
    image_url VARCHAR(512),
    audio_url VARCHAR(512),
    video_url VARCHAR(512),
    duration DOUBLE DEFAULT 5.0,
    status VARCHAR(32) DEFAULT 'PENDING',
    image_prompt TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 为已有分镜表添加video_url列（H2兼容）
ALTER TABLE storyboard_scene ADD COLUMN IF NOT EXISTS video_url VARCHAR(512);

-- 为已有项目表添加outline列
ALTER TABLE project ADD COLUMN IF NOT EXISTS outline TEXT;

-- 为已有章节表添加description列
ALTER TABLE chapter ADD COLUMN IF NOT EXISTS description TEXT;

-- 生成任务表
CREATE TABLE IF NOT EXISTS generation_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT,
    chapter_id BIGINT,
    task_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) DEFAULT 'PENDING',
    progress INT DEFAULT 0,
    total_steps INT DEFAULT 0,
    completed_steps INT DEFAULT 0,
    error_msg TEXT,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 角色表
CREATE TABLE IF NOT EXISTS story_character (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id BIGINT NOT NULL,
    chapter_id BIGINT,
    name VARCHAR(128),
    role VARCHAR(64),
    gender VARCHAR(32),
    age VARCHAR(32),
    appearance TEXT,
    personality TEXT,
    background TEXT,
    relationships TEXT,
    avatar_url VARCHAR(512),
    image_prompt TEXT,
    speech_style TEXT,
    status VARCHAR(32) DEFAULT 'PENDING',
    sort_order INT DEFAULT 0,
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
