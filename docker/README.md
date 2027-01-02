# CAT 4.4.0-SNAPSHOT Docker 部署

从仓库根目录执行。先用 npm 生成管理端的 JS 和 CSS，Dockerfile 会将这些资源和服务端代码一起打包。构建阶段使用 JDK 25，运行阶段使用 JRE 25。

```bash
npm --prefix cat-home/frontend ci
npm --prefix cat-home/frontend run build
docker build -f docker/Dockerfile -t cat:4.4.0-SNAPSHOT-jdk25 .
```

镜像将 `cat-boot-4.4.0-SNAPSHOT.jar` 安装到 `/app/cat-boot.jar`。使用仓库提供的 MySQL 服务时，先检查 [Compose 配置](docker-compose.yml) 中的数据库、数据目录和端口映射，再执行以下命令。

```bash
docker compose -f docker/docker-compose.yml up -d
```

默认 HTTP 端口为 `8080`，消息接收端口为 `2280`。服务就绪后，访问 `http://localhost:8080/cat/mvc/health` 检查状态。上一正式版的变更见 [4.3.0 发布说明](../docs/RELEASE_v4.3.0.md)。
