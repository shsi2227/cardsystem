# 商品管理系统 · 生产库表结构
# 用法：mysql -uroot -p goods < schema.sql

CREATE DATABASE IF NOT EXISTS goods DEFAULT CHARSET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE goods;

CREATE TABLE IF NOT EXISTS product (
  id           BIGINT PRIMARY KEY AUTO_INCREMENT,
  name         VARCHAR(100)  NOT NULL COMMENT '商品名称',
  category     VARCHAR(50)   COMMENT '品类',
  cover_url    VARCHAR(500)  COMMENT '主图URL',
  buy_price    DECIMAL(12,2) COMMENT '买入价',
  sell_price    DECIMAL(12,2) COMMENT '卖出价',
  quantity     INT           NOT NULL DEFAULT 1 COMMENT '数量',
  has_defect   TINYINT(1)    NOT NULL DEFAULT 0 COMMENT '是否有瑕疵',
  defect_desc  VARCHAR(500)  COMMENT '瑕疵描述',
  remark       VARCHAR(1000) COMMENT '备注',
  created_at   DATETIME      NOT NULL,
  updated_at   DATETIME      NOT NULL,
  KEY idx_category (category)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品';

CREATE TABLE IF NOT EXISTS price_record (
  id          BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id  BIGINT        NOT NULL,
  price_date  DATE          NOT NULL COMMENT '价格日期',
  price       DECIMAL(12,2) NOT NULL COMMENT '当日价格',
  note        VARCHAR(500)  COMMENT '调价说明',
  created_at  DATETIME      NOT NULL,
  UNIQUE KEY uk_product_date (product_id, price_date),
  KEY idx_product (product_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品价格流水';
