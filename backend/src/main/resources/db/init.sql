-- 创建数据库
CREATE DATABASE IF NOT EXISTS library DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE library;

-- 用户表
CREATE TABLE IF NOT EXISTS `user` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    `password` VARCHAR(100) NOT NULL COMMENT '密码',
    `real_name` VARCHAR(50) COMMENT '真实姓名',
    `phone` VARCHAR(20) COMMENT '手机号',
    `email` VARCHAR(100) COMMENT '邮箱',
    `role` TINYINT DEFAULT 0 COMMENT '角色 0-普通用户 1-管理员',
    `status` TINYINT DEFAULT 1 COMMENT '状态 0-禁用 1-启用',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

-- 分类表
CREATE TABLE IF NOT EXISTS `category` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT '分类名称',
    `parent_id` BIGINT DEFAULT 0 COMMENT '父分类ID',
    `sort` INT DEFAULT 0 COMMENT '排序',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='分类表';

-- 图书表
CREATE TABLE IF NOT EXISTS `book` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `isbn` VARCHAR(20) COMMENT 'ISBN',
    `title` VARCHAR(200) NOT NULL COMMENT '书名',
    `author` VARCHAR(100) COMMENT '作者',
    `publisher` VARCHAR(100) COMMENT '出版社',
    `publish_date` VARCHAR(20) COMMENT '出版日期',
    `category_id` BIGINT COMMENT '分类ID',
    `price` DECIMAL(10,2) COMMENT '价格',
    `stock` INT DEFAULT 0 COMMENT '库存总量',
    `available` INT DEFAULT 0 COMMENT '可借数量',
    `description` TEXT COMMENT '简介',
    `cover_url` VARCHAR(500) COMMENT '封面URL',
    `status` TINYINT DEFAULT 1 COMMENT '状态 0-下架 1-上架',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='图书表';

-- 借阅记录表
CREATE TABLE IF NOT EXISTS `borrow_record` (
    `id` BIGINT PRIMARY KEY AUTO_INCREMENT,
    `user_id` BIGINT NOT NULL COMMENT '用户ID',
    `book_id` BIGINT NOT NULL COMMENT '图书ID',
    `borrow_date` DATE NOT NULL COMMENT '借阅日期',
    `due_date` DATE NOT NULL COMMENT '应还日期',
    `return_date` DATE COMMENT '实际归还日期',
    `status` TINYINT DEFAULT 0 COMMENT '状态 0-借阅中 1-已归还 2-已逾期',
    `renew_count` INT DEFAULT 0 COMMENT '续借次数',
    `deleted` TINYINT DEFAULT 0 COMMENT '删除标记',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP,
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_book_id` (`book_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='借阅记录表';

-- 初始化管理员账号 密码: admin123 (启动时由 DataInitializer 设置)
INSERT INTO `user` (`username`, `password`, `real_name`, `role`, `status`) VALUES
('admin', 'INIT_PLACEHOLDER', '系统管理员', 1, 1);

-- 初始化测试用户 密码: user123 (启动时由 DataInitializer 设置)
INSERT INTO `user` (`username`, `password`, `real_name`, `role`, `status`) VALUES
('user', 'INIT_PLACEHOLDER', '测试用户', 0, 1);

-- 初始化分类
INSERT INTO `category` (`name`, `parent_id`, `sort`) VALUES
('文学', 0, 1),
('科技', 0, 2),
('历史', 0, 3),
('艺术', 0, 4),
('经济', 0, 5);

-- 初始化图书
INSERT INTO `book` (`isbn`, `title`, `author`, `publisher`, `publish_date`, `category_id`, `price`, `stock`, `available`, `description`, `status`) VALUES
('9787020002207', '红楼梦', '曹雪芹', '人民文学出版社', '1996-12', 1, 59.70, 10, 10, '中国古典四大名著之一', 1),
('9787020008735', '三国演义', '罗贯中', '人民文学出版社', '1998-05', 1, 39.50, 8, 8, '中国古典四大名著之一', 1),
('9787115546081', 'Java核心技术', 'Cay S. Horstmann', '人民邮电出版社', '2020-09', 2, 149.00, 5, 5, 'Java经典教程', 1),
('9787111641247', '深入理解计算机系统', 'Randal E. Bryant', '机械工业出版社', '2019-12', 2, 139.00, 3, 3, '计算机科学经典教材', 1),
('9787101003048', '史记', '司马迁', '中华书局', '1982-11', 3, 125.00, 6, 6, '中国第一部纪传体通史', 1);
