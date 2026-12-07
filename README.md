# 商品管理系统（goods-system）

一套面向**个人卖家 / 二手商家 / 小型团队**的商品管理 + 展示图生成系统，已包含可直接运行的全栈实现。

- PC 后台：Vue 3 + Element Plus + ECharts
- 后端：Spring Boot 3 + JPA（演示 H2，生产 MySQL）
- 小程序：uniapp（Vue3）源码，共用同一套 API
- 部署：Docker Compose + Nginx + HTTPS

## 功能

| 模块 | 说明 |
| --- | --- |
| 商品库 | 图片、名称、品类、买入价、卖出价、数量、瑕疵（有/无 + 描述）、备注 |
| 筛选查询 | 关键字、品类、有无瑕疵、按价格/数量/时间排序 |
| 价格记录 | 按日记录价格（同一天重复提交覆盖），自动绘制价格曲线，支持多商品对比 |
| 展示图 | 勾选多个商品 → 勾选要展示的字段 → 生成一张长图，未勾选字段不渲染 |
| 多端适配 | PC / 手机浏览器自适应；小程序端 Canvas 生成同样的长图 |

## 30 秒跑起来（演示环境，无需 MySQL）

```bash
cd backend
mvn -DskipTests package
java -jar target/goods-server.jar
# 打开 http://localhost:8080
```

首次启动会自动写入 10 条演示商品与近 14 天价格记录（存在 `backend/data/` 的 H2 文件库中）。

## 二次开发

```bash
# 前端热更新（端口 5173，自动代理 /api 到 8080）
cd frontend && npm install && npm run dev

# 后端
cd backend && mvn spring-boot:run

# 前端打包并放进后端 static，一个 jar 对外服务
cd frontend && npm run build
cp -r dist/* ../backend/src/main/resources/static/
cd ../backend && mvn -DskipTests package
```

## 切换到 MySQL（生产）

1. 建库导入表结构：`mysql -uroot -p < deploy/mysql/schema.sql`（或让 JPA 自动建表）
2. 打开 `backend/pom.xml`，放开 `mysql-connector-j` 依赖注释
3. 修改 `backend/src/main/resources/application.yml` 的 datasource（示例已写在注释里）
4. 重新打包启动

## 小程序

1. 用 HBuilderX 打开 `miniapp/`，在 `manifest.json` 填入你的微信小程序 AppID
2. 改 `miniapp/utils/request.js` 的 `BASE_URL` 为你**已备案的 HTTPS 域名**
3. 微信公众平台上配置服务器合法域名（request / uploadFile / downloadFile）
4. 运行到微信开发者工具调试，上传代码提审发布

## 部署到服务器

```bash
# 一、Docker（推荐）
cd goods-system
cp deploy/.env.example deploy/.env && vi deploy/.env   # 改数据库密码
mkdir -p deploy/certs                                    # 放 fullchain.pem / privkey.pem
docker compose -f deploy/docker-compose.yml up -d --build

# 二、传统方式
# 1) 安装 MySQL 8 并导入 deploy/mysql/schema.sql
# 2) java -jar backend/target/goods-server.jar
# 3) Nginx 配置参考 deploy/nginx.conf（含 HTTPS、上传限流、禁用 h2-console）
```

上线前请务必：

- 加登录鉴权（JWT），当前原型未做权限控制
- 生产环境关闭 H2 Console
- 配置每日备份：`mysqldump` + `uploads/` 目录打包

## 目录结构

```
goods-system/
├── backend/                 Spring Boot 后端（含打包后的前端静态资源）
│   └── src/main/java/com/goods/
│       ├── controller/      商品、上传接口
│       ├── entity/          Product / PriceRecord
│       ├── repo/            JPA Repository
│       └── config/          静态资源映射、演示数据初始化
├── frontend/                Vue 3 管理端
│   └── src/components/      商品库 / 价格走势 / 展示图生成
├── miniapp/                 uniapp 小程序工程
├── deploy/                  Dockerfile、docker-compose、nginx、SQL
└── docs/方案设计.md          完整解决方案（架构、库表、接口、部署、工期）
```

## 常见问题

**Q：导出的长图很模糊？**
A：PC 端以 2 倍缩放渲染（1360px 宽），发微信不会糊；小程序端用 `destWidth = canvas.width`（已乘 dpr）导出。

**Q：图片存在哪？**
A：`backend/uploads/` 目录，按年月分文件夹。要上云只需改 `UploadController`，换成 OSS/COS SDK，URL 不变。

**Q：一天记两次价格怎么办？**
A：`price_record` 有 `(product_id, price_date)` 唯一索引，第二次提交会覆盖当天记录，曲线不会出现重复点。

**Q：换服务器怎么迁移？**
A：拷贝 `uploads/` + 导出 MySQL，或直接迁移整个 Docker volume（`mysql_data`、`uploads_data`）。
