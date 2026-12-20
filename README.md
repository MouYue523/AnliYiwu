# 安理易物 · 安徽理工大学校园二手交易平台

面向安徽理工大学（山南校区 / 洞山校区）的校园闲置交易平台：学生可以发布和检索闲置、收藏留言、求购应征、下单交易并互评；管理员可以管理商品、处理举报、管理用户和首页轮播图。

> 本项目基于 MIT 协议开源项目 [wsk1103/Used-Trading-Platform2](https://github.com/wsk1103/Used-Trading-Platform2) 二次开发，详细说明见文末「开源合规声明」。

## 功能清单

**学生端（Vue3 + TS）**
- 账号：手机号 / 昵称登录注册，填写「真实姓名 + 学院 + 学号」自动获得学号认证标识
- 首页：搜索、校区筛选（山南校区 / 洞山校区）、分类筛选、排序、轮播图、Redis 缓存的热门好物
- 闲置：发布（图片上传）、编辑、下架、详情、收藏 / 取消收藏、留言、举报
- 求购墙：发布求购（预算区间）、应征（报价 + 说明）、发布者采纳 / 拒绝 / 关闭
- 订单状态机：`PENDING_PAYMENT → PAID → SHIPPED → COMPLETED / CANCELLED`
  - 下单原子扣减库存并锁定商品（RESERVED），取消自动归还库存并恢复在售
  - 买家模拟支付、卖家发货、买家确认收货，完成后商品置为 SOLD
  - 订单完成后买家可评价一次（1-5 星），并影响卖家信用分
- 个人中心：资料编辑、学号认证、我发布的 / 我买到的 / 我卖出的 / 我的收藏 / 我的求购

**管理后台（Vue3 + ECharts）**
- 数据概览：用户 / 商品 / 订单 / 求购 / 待处理举报统计，订单状态饼图、分类商品柱状图
- 商品管理：按状态 / 关键词筛选，下架 / 恢复上架 / 封禁
- 举报处理：通过举报自动封禁商品，或驳回并填写处理说明
- 用户管理：搜索、启用 / 禁用普通用户
- 轮播图管理：新增、编辑、删除、启用 / 停用

**后端亮点**
- Spring Boot 3.3 + Java 17 + MyBatis-Plus 3.5，统一返回体 `Result<T>` 与全局异常处理
- Spring Security + JWT（jjwt 0.12）+ BCrypt；退出登录的 token 写入 Redis 黑名单即时失效
- Redis 缓存热门商品列表（TTL 3 分钟，发布 / 修改 / 下架 / 下单 / 取消 / 完成时主动失效）
- 订单状态机与角色校验、原子库存扣减（防止并发超卖）
- Knife4j / OpenAPI 3 接口文档
- 文件上传（类型与大小校验，本地存储 + 静态映射）

## 技术栈

| 层 | 技术 |
|---|---|
| 前端 | Vue 3.5、TypeScript、Vite 5、Vue Router 4、Pinia、Element Plus、Axios、ECharts 5 |
| 后端 | Java 17、Spring Boot 3.3.5、Spring Security、MyBatis-Plus 3.5.7、MySQL 8、Redis、JWT、Knife4j 4.5 |
| 部署 | Docker Compose、Nginx |

## 目录结构

```
anli-yiwu/
├── backend/                 Spring Boot 后端（Maven）
├── frontend/                Vue3 + TS 前端（Vite）
├── docker-compose.yml       MySQL + Redis + 后端 + 前端一键部署
├── sql/schema.sql           建库建表 + 分类 / 轮播图初始数据
├── scripts/start-dev.ps1    本地一键启动脚本
├── scripts/share-tunnel.ps1 临时公网分享脚本（tunnelmole）
├── LICENSE                  MIT 协议（保留原作者版权声明）
└── README.md
```

## 本地启动

### 环境说明

作者本机在 `D:\soft\anli-dev` 安装了便携版工具（不写注册表、不改系统环境变量，以下路径仅作示例，可按自己的环境调整）：

| 工具 | 路径 |
|---|---|
| JDK 17 | `D:\soft\anli-dev\jdk17\jdk-17.0.21.1+2` |
| Maven 3.9.16 | `D:\soft\anli-dev\maven\apache-maven-3.9.16` |
| MySQL 8.0.28 | `D:\soft\anli-dev\mysql\mysql-8.0.28-winx64`（数据目录 `D:\soft\anli-dev\mysql-data`） |
| Redis 5.0.14.1 | `D:\soft\anli-dev\redis` |

### 一键启动

```powershell
powershell -ExecutionPolicy Bypass -File scripts\start-dev.ps1
```

启动完成后访问：

- 前台：<http://localhost:5173>
- 接口文档：<http://localhost:8080/doc.html>

### 演示账号

| 角色 | 账号 | 密码 |
|---|---|---|
| 管理员 | `admin` | `admin123` |
| 演示买家 | `13800138002` | `123456` |
| 演示卖家 | `13800138001` | `123456` |

### 手动启动

```powershell
# 1. 启动 MySQL（数据目录 D:\soft\anli-dev\mysql-data，root 密码 123456）
D:\soft\anli-dev\mysql\mysql-8.0.28-winx64\bin\mysqld.exe --defaults-file=D:\soft\anli-dev\mysql\my.ini

# 2. 启动 Redis
D:\soft\anli-dev\redis\redis-server.exe D:\soft\anli-dev\redis\redis.windows.conf

# 3. 首次使用：导入数据库（之后无需重复执行，会重置数据）
D:\soft\anli-dev\mysql\mysql-8.0.28-winx64\bin\mysql.exe -uroot -p123456 --default-character-set=utf8mb4 -e "source sql/schema.sql"

# 4. 打包并启动后端
$env:JAVA_HOME = "D:\soft\anli-dev\jdk17\jdk-17.0.21.1+2"
cd backend
D:\soft\anli-dev\maven\apache-maven-3.9.16\bin\mvn.cmd -DskipTests package
D:\soft\anli-dev\jdk17\jdk-17.0.21.1+2\bin\java.exe -jar target\anli-yiwu-backend-1.0.0.jar

# 5. 启动前端
cd ..\frontend
npm install
npm run dev
```

首次启动后端时，`SeedDataInitializer` 会自动插入演示用户、8 件闲置和 2 条求购（仅当 `app_user` 表为空时执行）。

## Docker 部署

```bash
# 修改环境变量（可选）：DB_PASSWORD、JWT_SECRET
docker compose up -d --build
```

- 前端：`http://服务器IP`
- 后端接口：`http://服务器IP/api/...`（Nginx 反向代理到 backend:8080）
- 上传图片持久化在 `upload_data` 卷，MySQL 数据在 `mysql_data` 卷

## 上线方案（低成本）

1. **阿里云 / 腾讯云学生机**（约 9.9–38 元/月，2C2G 足够）：装 Docker 后 `docker compose up -d --build`，安全组放行 80 端口；域名可选（国内服务器需备案，用 `IP:80` 直接访问也可以）。
2. **免费试用额度**：阿里云 ECS 免费试用、腾讯云轻量应用服务器新人活动，适合录演示视频和面试展示期（通常 1–3 个月）。
3. **临时公网演示**：本地启动后用内网穿透（cpolar / 花生壳 / frp）把 5173 或 8080 暴露成公网链接，适合求职期间快速给面试官看；面试前启动即可。
4. **纯静态展示（备选）**：只有前端需要给面试官看界面时，可以录 2–3 分钟演示视频 + 把前端部署到 Vercel/Netlify 并指向一个演示用后端，但完整联调效果仍建议学生机。

安全提醒：上线时务必修改默认密码、`JWT_SECRET` 和 `admin` 默认密码，并关闭或限制接口文档入口。

### 临时公网分享（不买服务器也能给别人看）

本地服务启动后，用免费隧道把生产构建预览服务（4173）映射成 HTTPS 公网链接：

```powershell
powershell -ExecutionPolicy Bypass -File scripts\share-tunnel.ps1
```

脚本会自动检查 4173 是否在运行，未运行则先启动 `frontend/preview-server.mjs`（Brotli/gzip 压缩 + 静态资源长缓存 + `/api` `/uploads` `/seed` 反向代理到 8080），再通过 tunnelmole 建立隧道。终端会输出形如 `https://xxxx.tunnelmole.net` 的地址，发给别人即可打开；窗口关闭或电脑休眠后链接失效，重新运行会得到新地址。由于该链接映射的是本机服务，别人浏览和操作走的是你电脑上的服务，**分享期间电脑需保持开机、网络不断**。

提示：
- 公网分享**不要用 5173 开发模式**——开发模式下浏览器要单独加载几百个模块，经隧道会一直转圈；生产构建 + Brotli 后首屏只需几个文件（约 4–6 秒加载完，静态资源带一年缓存，二次访问只走 HTML 和接口）。
- 曾尝试 serveo（匿名隧道 10 分钟过期 + 浏览器警告页）与 cloudflared 快速隧道（当前出口 IP 被 429 限流），最终改用 tunnelmole。

注意：登录页带有演示账号快捷填充（含管理员 `admin / admin123`），公开分享时任何人都可以登录后台修改数据。可以先用管理员账号体验，演示数据可重新导入 `sql/schema.sql` 恢复。

## 开源合规声明

本项目基于 **wsk1103/Used-Trading-Platform2**（MIT License，Copyright (c) 2019 wsk1103）二次开发：

- **保留**：原项目 `LICENSE` 及版权声明；沿用其校园二手交易平台的业务领域模型与数据库表设计的整体思路（用户、闲置商品、求购、订单、收藏、留言等）。
- **重写与新增**：后端由 Spring Boot 2.6 + Thymeleaf 服务端渲染重构为 Spring Boot 3.3 + Java 17 的 REST API 架构；新增 Vue 3 + TypeScript 前后端分离前端、管理后台与 ECharts 数据可视化；新增 JWT + BCrypt 认证、Redis 热门商品缓存与登录态黑名单、订单状态机与评价体系、举报审核、校区筛选、学号认证、Knife4j 接口文档、Docker Compose 部署；全部代码均重新编写并完成联调测试。
- **未使用**：`lvr1997/kd-second-hand-workshop`（无 LICENSE）的任何代码与素材，仅参考其功能清单中的求购、举报、轮播图等业务思路自行实现。

## 简历写法参考

> **安理易物 · 安徽理工大学校园二手交易平台（基于 MIT 开源项目二次开发）**
> 技术栈：Java 17 / Spring Boot 3 / MyBatis-Plus / MySQL / Redis / JWT / Vue 3 / TypeScript / Docker
> - 基于开源项目 Used-Trading-Platform2（MIT）重构为前后端分离架构，独立完成数据库再设计、后端 REST 接口、Vue3 前台与管理后台；
> - 实现 JWT + BCrypt 登录与 Redis 令牌黑名单，Redis 缓存热门商品列表并在写操作时主动失效；
> - 设计订单状态机（待付款→待发货→待收货→已完成/已取消）与角色权限校验，使用原子更新扣减库存防止并发超卖，取消订单自动归还库存；
> - 新增求购墙与应征采纳、订单互评与信用分、举报审核、校区分组与学号认证等功能，使用 Docker Compose 一键部署。
