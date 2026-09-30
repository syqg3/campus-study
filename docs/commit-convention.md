# 提交信息规范与 PR 自审清单

## 1. 提交信息格式

`<type>(<scope>): <subject>`

- type：`feat` 新功能 / `fix` 缺陷修复 / `docs` 文档 / `style` 格式 / `refactor` 重构 / `test` 测试 / `chore` 构建与配置
- scope：`ai`、`material`、`order`、`community`、`auth`、`db`、`ui` 等模块名
- subject：中文祈使句，不超过 50 字，说明「做了什么」，不以句号结尾

示例：

- `feat(ai): 接入大模型 API 实现课程问答`
- `fix(material): 修复价格区间为空时误拼查询条件`

## 2. 分支命名

- 功能分支：`feature/<模块名>`，如 `feature/ai-qa`、`feature/material`
- 修复分支：`hotfix/<问题简述>`，仅用于 `main` 的紧急修复

## 3. PR 自审清单（合并前逐项确认）

1. 变更范围与标题一致，没有夹带无关文件；
2. 公共类（`Result`、全局配置、鉴权拦截器）的改动已在 PR 描述中说明原因；
3. 本地 `mvn -q compile` 与相关单元测试通过；
4. 涉及数据库变更已同步 `sql/` 下的脚本；
5. 没有硬编码密钥、本机绝对路径与调试输出；
6. 合并方式统一使用 Squash 或 Merge commit，合并后删除源分支。
