# Release v4.1.0

> 分支 `dev_202606_update` → `master`，共 206 个 commit，2105 个文件变更（+163,178 / -33,579 行）。

---

## 一、架构迁移：Unidal → Spring MVC + MyBatis（核心主线，~150 commits）

将整个项目从旧的 Unidal Web 框架迁移到 Spring MVC + MyBatis：

| 迁移内容 | 说明 |
|---|---|
| **DAO 层** | 移除全部旧 DAL 兼容模型（~20 张表的 DO/DAO），统一到 MyBatis + XML Mapper，数据访问代码收敛到 `cat-core` |
| **页面路由** | 将报表/配置/管理后台的全部 JSP 页面从 Unidal MVC 迁移到 Spring MVC（`SpringMvc*Controller`） |
| **Bean 注册** | 从 Plexus / `CatSpringContext` 静态查找迁移为 Spring `@Component` 组件扫描 + `@Resource` 注入 |
| **清理残留** | 移除 `DalException` 兼容层、Unidal DataSourceManager 兜底、Plexus 测试依赖、旧拼写 API 等 |

涉及 Java 文件：1,685 个（+126K / -25K 行）、MyBatis XML：241 个（+2.6K / -7.8K 行）

## 二、前端 Vue3 + ECharts 重构（~20 commits）

| 改动 | 说明 |
|---|---|
| **页面迁移** | Transaction / Problem / Event / Heartbeat / State / Matrix 等核心报表页迁移到 Vue 3 + TypeScript |
| **图表引擎** | 报表图表从旧方案迁移到 ECharts，优化饼图/折线图/柱状图展示 |
| **组件抽取** | 抽取 ReportShell 公共外壳、LoadingState 加载组件、格式化工具函数 |
| **主题系统** | 新增 teal / blue / purple 三套配色主题，用户可切换，含 CSS 变量 + ECharts 色板联动 |
| **品牌定制** | 登录页新增大众点评 logo，首页 `/cat` 自动跳转 `/cat/mvc/vue/r` |
| **告警配置** | Transaction 告警规则新增/编辑入口迁移到 Vue 配置页，支持监控规则、条件、子条件表单 |

涉及文件：46 个 Vue/TS（+12K 行）、105 个 JSP（+12K 行）、JS/CSS 1 个（+3K 行）

## 三、Bug 修复（~15 commits）

| 问题 | commit |
|---|---|
| Netty `ByteBuf.release()` 内存泄漏（两处） | `3b0d1b1b2`、`81632caab` |
| Transaction 页面 max 值全为 0 | `6c7963c4c` |
| 打点数据重复上报（×2） | `315b1f338` |
| 重启后数据丢失 | `e160d5fea` |
| 报表页面历史模式跳转丢失 | `c010bd4e3` |
| 中文乱码 | `c9cfefc08` |
| cat-client 拉取服务端配置 URL 错误 | `2bc9d9882` |
| task 查询 null 异常 | `5b9bf3246` |
| 字段默认值问题 | `db2017906` |

## 四、代码规范清理（~10 commits）

- 清理接口方法冗余 `public` 修饰符
- 规范化日志字段命名、异常堆栈内容
- 清理 `cat-home` / `cat-client` / `cat-core` 无用依赖
- 清理旧拼写 API 兼容层

## 五、部署运维

- 新增 `script/cat_service.sh`（CAT 服务脚本，279 行）
- 新增 `script/install_maven.cmd` / `.sh`
- `pom.xml` 大幅调整（576 行变更），修复依赖问题

## 六、项目文档

- `SPRING_COMPONENT_MIGRATION_INVENTORY.md`
- `SPRING_COMPONENT_MIGRATION_PREP.md`
- `SPRING_CONTEXT_MIGRATION_PLAN.md`
- `UNIDAL_WEB_REMOVAL_PLAN.md`
- `COMPONENT_SCAN_FULL_MIGRATION_PLAN.md`
- `JDK21_UPGRADE_PLAN.md`
