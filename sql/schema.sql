-- ============================================================
-- 安理易物 · 安徽理工大学校园二手交易平台 数据库结构
-- 数据库设计思路参考 wsk1103/Used-Trading-Platform2 (MIT)，
-- 表结构按前后端分离与业务扩展（校区、学号认证、求购墙、
-- 举报、评价、订单状态机）重新设计。
-- ============================================================
CREATE DATABASE IF NOT EXISTS anli_yiwu DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE anli_yiwu;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS review;
DROP TABLE IF EXISTS trade_order;
DROP TABLE IF EXISTS favorite;
DROP TABLE IF EXISTS goods_comment;
DROP TABLE IF EXISTS report;
DROP TABLE IF EXISTS wanted_reply;
DROP TABLE IF EXISTS wanted;
DROP TABLE IF EXISTS goods;
DROP TABLE IF EXISTS category;
DROP TABLE IF EXISTS carousel;
DROP TABLE IF EXISTS app_user;
SET FOREIGN_KEY_CHECKS = 1;

-- 用户表：含校区、学院、学号认证信息
CREATE TABLE app_user (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  username     VARCHAR(32)  NOT NULL COMMENT '昵称',
  password     VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
  phone        VARCHAR(20)  NOT NULL COMMENT '手机号（登录账号）',
  email        VARCHAR(64)  DEFAULT NULL,
  avatar       VARCHAR(255) DEFAULT NULL,
  campus       VARCHAR(20)  DEFAULT NULL COMMENT '山南校区 / 洞山校区',
  college      VARCHAR(64)  DEFAULT NULL COMMENT '学院',
  student_no   VARCHAR(32)  DEFAULT NULL COMMENT '学号',
  real_name    VARCHAR(32)  DEFAULT NULL COMMENT '真实姓名',
  verified     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否完成学号认证',
  role         VARCHAR(16)  NOT NULL DEFAULT 'USER' COMMENT 'USER / ADMIN',
  credit_score INT          NOT NULL DEFAULT 100 COMMENT '信用分',
  status       TINYINT      NOT NULL DEFAULT 1 COMMENT '1 正常 0 禁用',
  deleted      TINYINT      NOT NULL DEFAULT 0,
  created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_phone (phone),
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_student_no (student_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 商品分类
CREATE TABLE category (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  name   VARCHAR(32) NOT NULL,
  icon   VARCHAR(16) DEFAULT NULL,
  sort   INT         NOT NULL DEFAULT 0,
  status TINYINT     NOT NULL DEFAULT 1,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类';

-- 闲置商品
CREATE TABLE goods (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  title           VARCHAR(64)   NOT NULL,
  description     VARCHAR(1000) DEFAULT NULL,
  price           DECIMAL(10,2) NOT NULL,
  original_price  DECIMAL(10,2) DEFAULT NULL,
  category_id     BIGINT        NOT NULL,
  campus          VARCHAR(20)   NOT NULL COMMENT '山南校区 / 洞山校区',
  condition_level VARCHAR(20)   NOT NULL DEFAULT '九成新',
  stock           INT           NOT NULL DEFAULT 1,
  cover_url       VARCHAR(255)  DEFAULT NULL,
  images          VARCHAR(2000) DEFAULT NULL COMMENT 'JSON 数组',
  seller_id       BIGINT        NOT NULL,
  view_count      INT           NOT NULL DEFAULT 0,
  favorite_count  INT           NOT NULL DEFAULT 0,
  status          VARCHAR(20)   NOT NULL DEFAULT 'ON_SALE' COMMENT 'ON_SALE/RESERVED/SOLD/OFF_SHELF/BLOCKED',
  deleted         TINYINT       NOT NULL DEFAULT 0,
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_goods_category (category_id),
  KEY idx_goods_seller (seller_id),
  KEY idx_goods_status (status),
  KEY idx_goods_campus (campus)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='闲置商品';

-- 商品留言
CREATE TABLE goods_comment (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  goods_id   BIGINT       NOT NULL,
  user_id    BIGINT       NOT NULL,
  content    VARCHAR(500) NOT NULL,
  deleted    TINYINT      NOT NULL DEFAULT 0,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_comment_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品留言';

-- 收藏
CREATE TABLE favorite (
  id         BIGINT   NOT NULL AUTO_INCREMENT,
  user_id    BIGINT   NOT NULL,
  goods_id   BIGINT   NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_favorite_user_goods (user_id, goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收藏';

-- 求购墙
CREATE TABLE wanted (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  user_id      BIGINT        NOT NULL,
  title        VARCHAR(64)   NOT NULL,
  description  VARCHAR(1000) DEFAULT NULL,
  budget_min   DECIMAL(10,2) DEFAULT NULL,
  budget_max   DECIMAL(10,2) DEFAULT NULL,
  category_id  BIGINT        DEFAULT NULL,
  campus       VARCHAR(20)   NOT NULL,
  status       VARCHAR(16)   NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/CLOSED',
  reply_count  INT           NOT NULL DEFAULT 0,
  deleted      TINYINT       NOT NULL DEFAULT 0,
  created_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at   DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_wanted_user (user_id),
  KEY idx_wanted_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='求购墙';

-- 求购应征
CREATE TABLE wanted_reply (
  id            BIGINT        NOT NULL AUTO_INCREMENT,
  wanted_id     BIGINT        NOT NULL,
  user_id       BIGINT        NOT NULL,
  content       VARCHAR(500)  NOT NULL,
  offered_price DECIMAL(10,2) DEFAULT NULL,
  status        VARCHAR(16)   NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/ACCEPTED/REJECTED',
  deleted       TINYINT       NOT NULL DEFAULT 0,
  created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_reply_wanted (wanted_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='求购应征';

-- 订单（状态机：PENDING_PAYMENT -> PAID -> SHIPPED -> COMPLETED / CANCELLED）
CREATE TABLE trade_order (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  order_no        VARCHAR(32)   NOT NULL,
  goods_id        BIGINT        NOT NULL,
  buyer_id        BIGINT        NOT NULL,
  seller_id       BIGINT        NOT NULL,
  amount          DECIMAL(10,2) NOT NULL,
  campus          VARCHAR(20)   DEFAULT NULL,
  pickup_location VARCHAR(100)  DEFAULT NULL,
  remark          VARCHAR(255)  DEFAULT NULL,
  status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING_PAYMENT',
  paid_at         DATETIME      DEFAULT NULL,
  shipped_at      DATETIME      DEFAULT NULL,
  completed_at    DATETIME      DEFAULT NULL,
  cancelled_at    DATETIME      DEFAULT NULL,
  deleted         TINYINT       NOT NULL DEFAULT 0,
  created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_order_buyer (buyer_id),
  KEY idx_order_seller (seller_id),
  KEY idx_order_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单';

-- 交易评价
CREATE TABLE review (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  order_id    BIGINT       NOT NULL,
  goods_id    BIGINT       NOT NULL,
  reviewer_id BIGINT       NOT NULL,
  reviewee_id BIGINT       NOT NULL,
  rating      TINYINT      NOT NULL COMMENT '1-5 星',
  content     VARCHAR(500) DEFAULT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_review_order (order_id),
  KEY idx_review_goods (goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交易评价';

-- 举报
CREATE TABLE report (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  goods_id    BIGINT       NOT NULL,
  reporter_id BIGINT       NOT NULL,
  reason      VARCHAR(50)  NOT NULL,
  detail      VARCHAR(500) DEFAULT NULL,
  status      VARCHAR(16)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACCEPTED/REJECTED',
  handler_id  BIGINT       DEFAULT NULL,
  handle_note VARCHAR(255) DEFAULT NULL,
  created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  handled_at  DATETIME     DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_report_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='举报';

-- 首页轮播图
CREATE TABLE carousel (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  title      VARCHAR(64)  NOT NULL,
  image_url  VARCHAR(255) NOT NULL,
  link_url   VARCHAR(255) DEFAULT NULL,
  sort       INT          NOT NULL DEFAULT 0,
  status     TINYINT      NOT NULL DEFAULT 1,
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='轮播图';

-- 初始化分类
INSERT INTO category (id, name, icon, sort) VALUES
(1, '教材教辅', '📚', 1),
(2, '数码电子', '📱', 2),
(3, '自行车/电动车', '🚲', 3),
(4, '宿舍好物', '🛏️', 4),
(5, '运动器材', '🏸', 5),
(6, '其他杂物', '🧸', 6);

-- 初始化轮播图
INSERT INTO carousel (title, image_url, link_url, sort) VALUES
('安理易物 · 让闲置在校园里流动起来', '/seed/banner-1.svg', '/', 1),
('毕业季教材接力 · 学长学姐的书本别浪费', '/seed/banner-2.svg', '/?categoryId=1', 2),
('求购墙上线 · 想收什么直接发出来', '/seed/banner-3.svg', '/wanted', 3);
