# 图书管理系统

## How to Run

```bash
# 启动所有服务（默认端口：后端 8081，MySQL 13306）
docker-compose up --build -d

# 如果端口被占用，可以指定其他端口
BACKEND_PORT=18081 MYSQL_EXTERNAL_PORT=23306 docker-compose up --build -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down

# 停止并清除数据
docker-compose down -v
```

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| backend | 8081 | 后端API服务 |
| mysql | 13306 | MySQL数据库 |

## 测试账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | admin123 |
| 普通用户 | user | user123 |

## 题目内容

创建一个图书管理系统后端服务，包含以下功能：

- 用户管理：注册、登录、用户信息管理
- 图书管理：图书的增删改查、分类管理
- 借阅管理：借书、还书、续借功能
- 权限控制：管理员和普通用户角色区分

---

## 项目介绍

基于 Spring Boot 3.2 + MyBatis-Plus + MySQL 的图书管理系统后端服务。

### 技术栈

- JDK 17
- Spring Boot 3.2.0
- MyBatis-Plus 3.5.5
- Spring Security + JWT
- MySQL 8.0
- Docker & Docker Compose

### 功能特性

- 用户认证：JWT Token 认证，支持管理员和普通用户角色
- 图书管理：支持图书的增删改查、按分类/关键词搜索
- 分类管理：图书分类的增删改查
- 借阅管理：借书（最多5本）、还书、续借（最多2次，每次15天）
- 安全特性：密码 BCrypt 加密、JWT 认证、CORS 跨域支持
- 日志管理：支持文件日志，可配置日志级别
- 健康检查：提供 /health 端点

### API 接口

#### 认证接口（公开）
- `POST /api/auth/login` - 用户登录
- `POST /api/auth/register` - 用户注册

#### 图书接口
- `GET /api/books/list` - 图书列表（公开）
- `GET /api/books/{id}` - 图书详情（公开）
- `POST /api/books` - 新增图书（需认证）
- `PUT /api/books` - 更新图书（需认证）
- `DELETE /api/books/{id}` - 删除图书（需认证）

#### 分类接口
- `GET /api/categories` - 分类列表（公开）
- `POST /api/categories` - 新增分类（需认证）
- `PUT /api/categories` - 更新分类（需认证）
- `DELETE /api/categories/{id}` - 删除分类（需认证）

#### 借阅接口（需认证）
- `GET /api/borrows` - 借阅记录列表
- `GET /api/borrows/my` - 我的借阅记录
- `POST /api/borrows/borrow?bookId={id}` - 借书
- `POST /api/borrows/return/{id}` - 还书
- `POST /api/borrows/renew/{id}` - 续借

#### 用户接口（需认证）
- `GET /api/users` - 用户列表
- `GET /api/users/me` - 当前用户信息
- `PUT /api/users` - 更新用户
- `PUT /api/users/status/{id}?status={0|1}` - 更新用户状态
- `DELETE /api/users/{id}` - 删除用户

#### 健康检查
- `GET /health` - 服务健康状态

### 项目结构

```
backend/
├── src/main/java/com/library/
│   ├── common/          # 通用类（Result、PageResult）
│   ├── config/          # 配置类（Security、MyBatis-Plus）
│   ├── controller/      # 控制器
│   ├── dto/             # 数据传输对象
│   ├── entity/          # 实体类
│   ├── exception/       # 全局异常处理
│   ├── mapper/          # MyBatis Mapper
│   ├── security/        # JWT 认证过滤器
│   ├── service/         # 服务层
│   └── util/            # 工具类（JwtUtil）
├── src/main/resources/
│   ├── db/init.sql      # 数据库初始化脚本
│   └── application.yml  # 配置文件
├── Dockerfile
└── pom.xml
```

### 环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| MYSQL_HOST | localhost | MySQL 主机 |
| MYSQL_PORT | 3306 | MySQL 端口 |
| MYSQL_DATABASE | library | 数据库名 |
| MYSQL_USER | root | 数据库用户 |
| MYSQL_PASSWORD | root123 | 数据库密码 |
| JWT_SECRET | - | JWT 密钥 |
| LOG_LEVEL | info | 日志级别 |
