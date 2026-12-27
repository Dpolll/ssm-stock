-- ============================================================
-- 《基于 SSM 的股票 K 线分析与选股系统》 建库建表
-- 目标库：MySQL 8.0 / utf8mb4
-- 口径：日线（klt=101）· 前复权（fqt=1）· 沪深300 成分股
-- ============================================================

CREATE DATABASE IF NOT EXISTS stock_ssm
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE stock_ssm;

-- ------------------------------------------------------------
-- 1. 股票基础信息（股票池：沪深300 成分股）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS stock;
CREATE TABLE stock (
  code       VARCHAR(10)  NOT NULL COMMENT '股票代码，如 600519',
  name       VARCHAR(40)  NOT NULL COMMENT '股票名称',
  market     TINYINT      NOT NULL COMMENT '东财 secid 的市场位：1=沪，0=深',
  industry   VARCHAR(40)  DEFAULT NULL COMMENT '所属行业（可空，非必做）',
  is_hs300   TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '是否沪深300成分股',
  updated_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (code),
  KEY idx_stock_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='股票基础信息';

-- ------------------------------------------------------------
-- 2. 日线行情（15 万行量级：300 只 × 约 500 个交易日）
--    PK(code, trade_date) 让「按股票取一段时间」直接走聚集索引
-- ------------------------------------------------------------
DROP TABLE IF EXISTS stock_daily;
CREATE TABLE stock_daily (
  code       VARCHAR(10)   NOT NULL COMMENT '股票代码',
  trade_date DATE          NOT NULL COMMENT '交易日（接口返回的日期，不自己造交易日历）',
  open       DECIMAL(12,3) NOT NULL COMMENT '开盘价（前复权）',
  high       DECIMAL(12,3) NOT NULL COMMENT '最高价',
  low        DECIMAL(12,3) NOT NULL COMMENT '最低价',
  close      DECIMAL(12,3) NOT NULL COMMENT '收盘价',
  volume     BIGINT        NOT NULL DEFAULT 0 COMMENT '成交量（手，接口 f56）',
  amount     DECIMAL(20,2) NOT NULL DEFAULT 0 COMMENT '成交额（元，接口 f57）',
  pct_chg    DECIMAL(8,3)  DEFAULT NULL COMMENT '涨跌幅 %（接口 f59，不是 f58！f58 是振幅）',
  PRIMARY KEY (code, trade_date),
  KEY idx_daily_date (trade_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='日线行情（前复权）';

-- ------------------------------------------------------------
-- 3. 用户（HandlerInterceptor + Session + 角色）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
  id         BIGINT       NOT NULL AUTO_INCREMENT,
  username   VARCHAR(40)  NOT NULL,
  password   VARCHAR(100) NOT NULL COMMENT 'BCryptPasswordEncoder 加密后的哈希，禁止存明文',
  role       VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT 'USER | ADMIN',
  created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_name (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- ------------------------------------------------------------
-- 4. 自选股
-- ------------------------------------------------------------
DROP TABLE IF EXISTS watchlist;
CREATE TABLE watchlist (
  id         BIGINT      NOT NULL AUTO_INCREMENT,
  user_id    BIGINT      NOT NULL,
  code       VARCHAR(10) NOT NULL,
  sort_no    INT         NOT NULL DEFAULT 0,
  created_at DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_watch_user_code (user_id, code),
  KEY idx_watch_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='自选股';

-- ------------------------------------------------------------
-- 5. 抓取任务记录（后台「立即抓取」+ 定时任务 都写这里）
-- ------------------------------------------------------------
DROP TABLE IF EXISTS fetch_task;
CREATE TABLE fetch_task (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  started_at  DATETIME     NOT NULL,
  finished_at DATETIME     DEFAULT NULL,
  total       INT          NOT NULL DEFAULT 0 COMMENT '本次抓取股票数',
  ok          INT          NOT NULL DEFAULT 0,
  failed      INT          NOT NULL DEFAULT 0,
  status      VARCHAR(12)  NOT NULL DEFAULT 'RUNNING' COMMENT 'RUNNING | DONE | FAILED',
  message     VARCHAR(1000) DEFAULT NULL COMMENT '失败摘要（最多存前几条失败代码）',
  PRIMARY KEY (id),
  KEY idx_task_started (started_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='行情抓取任务记录';
