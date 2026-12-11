# 安装部署

## 环境要求

- JDK 17+ 与 Maven 3.9+
- Node.js 20+ 与 pnpm
- MySQL 8（可通过 Docker 启动）

## 快速启动

1. 复制环境变量模板并按需修改：

```bash
cp .env.example .env
```

2. 启动数据库并自动导入初始化脚本：

```bash
docker compose up mysql -d
```

3. 启动后端与管理后台：

```bash
npm run dev:backend
npm run dev:manager
```

4. 在浏览器打开 `http://localhost:3000` 并使用默认账号登录（见 .env.example），即可开始编辑文档。
