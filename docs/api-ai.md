# AI 课程问答接口说明（v0.1）

## POST /api/ai/ask

请求头：`Authorization: Bearer <token>`

请求体：

```json
{
  "courseId": 12,
  "question": "进程调度中时间片轮转和短作业优先的区别是什么？"
}
```

响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "chatId": 1001,
    "answer": "1. 核心区别……",
    "responseMs": 1830,
    "citedMaterials": ["操作系统考研真题（¥25.00）"]
  }
}
```

说明：回答结合课程知识库生成，同时按课程推荐在售的二手资料（最多 3 条）；
大模型服务不可用时返回业务码 5001。

## GET /api/ai/history?page=1&size=10

按当前登录用户返回历史问答记录，按时间倒序分页。

## POST /api/ai/{chatId}/feedback?feedback=1

对某条问答记录反馈：1 有用 / 2 没用；记录不存在返回业务码 4004。
