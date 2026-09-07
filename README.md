# 校园智学助手（campus-study）

基于 AI 助手的「校园智学助手」——大学生课程学习与二手学习资料循环平台。面向本校本科生提供
AI 课程问答、个性化复习计划，以及教材 / 笔记 / 考研真题 / 复习 PPT 等二手学习资料的发布、检索、交换与评价。

## 技术栈
- 后端：Spring Boot 3.3、MyBatis-Plus 3.5、MySQL 8.0、Redis 7.2、JWT
- 前端：Vue 3、Vite 5、Element Plus、Pinia
- 测试：JUnit 5、Postman、JMeter
- 部署：Docker、Docker Compose、Nginx

## 目录结构
- `backend/` 后端服务（Spring Boot）
- `frontend/` 前端工程（Vue 3 + Vite）
- `sql/` 数据库脚本
- `docs/` 需求规格、提交规范与接口文档
- `.github/` PR 模板

## 分支模型
- `main`：可发布版本，只接受来自 `dev` 的合并请求（PR）
- `dev`：集成分支，各功能分支合并到此分支联调
- `feature/*`：功能分支，一个需求一条，完成后提交 PR 合并回 `dev`

## 提交规范
见 `docs/commit-convention.md`，格式为 `type(scope): subject`。
