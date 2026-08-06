# 校园低碳生活积分管理系统

基于 Spring Boot 与 Uni-app 开发的前后端分离项目，面向校园低碳生活场景，提供用户注册登录、任务提交、凭证上传、管理员审核、积分发放、个人统计及排行榜等功能。

## 技术栈

- 后端：Java 21、Spring Boot、Spring Security、JWT、Spring Data JPA、MySQL
- 前端：Uni-app、Vue

## 项目结构

```text
backend/   Spring Boot 后端服务
frontend/  Uni-app 前端项目
```

## 核心功能

- 使用 JWT 实现无状态认证，并区分普通用户与管理员角色权限。
- 用户提交低碳任务及图片凭证，任务进入待审核状态。
- 管理员发布任务、查看待审核记录，并执行通过或驳回操作及反馈备注。
- 审核通过后，使用事务同步更新任务状态、用户积分和累计减碳值。
- 提供个人任务统计，以及总榜、周榜、月榜排行榜。

## 本地运行

### 环境要求

- JDK 21（Spring Boot 3.x 至少需要 JDK 17）
- MySQL 8.x
- IntelliJ IDEA，用于运行后端
- HBuilderX，用于运行 Uni-app 前端

### 启动步骤

1. 在 MySQL 中创建 `carbon_db` 数据库。
2. 在 IntelliJ IDEA 的运行配置或终端中设置以下后端环境变量：

```text
DB_URL=jdbc:mysql://localhost:3306/carbon_db?useSSL=false&serverTimezone=Asia/Shanghai&characterEncoding=UTF-8
DB_USERNAME=root
DB_PASSWORD=你的数据库密码
JWT_SECRET=不少于32个字符的随机密钥
```

3. 使用 JDK 21 打开 `backend` 目录，运行 `CarbonBackendApplication`，后端默认端口为 `8080`。
4. 使用 HBuilderX 导入 `frontend` 目录，运行到浏览器、微信开发者工具或其他目标端。
5. 若后端地址或端口发生变化，请同步修改前端的接口基础地址。

项目配置了 `spring.jpa.hibernate.ddl-auto=update`，首次启动时会自动创建核心表。注册普通用户后，可在 MySQL 的 `users` 表中将该用户的 `role` 字段改为 `ADMIN`，以体验任务发布与审核功能。

## 核心业务流程

```text
登录 -> JWT 身份认证 -> 提交任务与凭证 -> 管理员审核
     -> 审核通过并发放积分 / 驳回并返回反馈 -> 统计与排行榜更新
```

## 配置安全

仓库不提交真实数据库密码和生产环境 JWT 密钥，请通过环境变量完成本地配置。
