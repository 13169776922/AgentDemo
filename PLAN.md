# Agent Demo 实现计划

> 生成时间：2026-04-04  
> 面试题目：实现一个最小可用的 Agent Demo，模拟完整用户请求处理流程

---

## 一、技术选型

| 层级 | 技术 | 理由 |
|------|------|------|
| 后端框架 | Spring Boot 4.0.5 (已有) | 已初始化，Java 17 |
| HTTP 工具 | Hutool HttpUtil (已有依赖) | 无需额外引入 OkHttp，直接调 MiniMax |
| JSON 处理 | Jackson (Spring Boot 内置) | 处理结构化响应 |
| 前端 | 原生 HTML + CSS + JavaScript | 无需 Node.js，直接放 static 目录 |
| LLM | MiniMax API（OpenAI 兼容接口） | 你已有 API Key，接入成本低 |

**不引入 React/Vue**：题目说不需要复杂 UI，Vanilla JS 足够，也更直观展示全栈能力。

---

## 二、项目目录结构（完成后）

```
agentDemo/
├── src/
│   └── main/
│       ├── java/com/example/agentdemo/
│       │   ├── AgentDemoApplication.java       # 启动类
│       │   ├── controller/
│       │   │   └── AgentController.java        # /api/agent 接口
│       │   ├── service/
│       │   │   └── MiniMaxService.java         # 调用 MiniMax API
│       │   └── dto/
│       │       ├── AgentRequest.java           # 请求体 DTO
│       │       └── AgentResponse.java          # 响应体 DTO
│       └── resources/
│           ├── application.yml                 # 配置文件（API Key 等）
│           └── static/
│               └── index.html                  # 前端单页面
├── pom.xml
└── README.md
```

---

## 三、后端实现细节

### 3.1 API 接口设计

```
POST /api/agent
Content-Type: application/json

请求体：
{ "input": "帮我总结今天的任务" }

响应体：
{
  "input":   "帮我总结今天的任务",
  "thought": "识别为总结类请求，需要梳理任务列表",
  "answer":  "今天的任务包括……"
}
```

### 3.2 MiniMax API 调用方式

使用 **OpenAI 兼容接口**（Java 用 Hutool 直接 HTTP 调用）：

- **Endpoint**：`https://api.minimaxi.com/v1/chat/completions`
- **Model**：`MiniMax-M2.7-highspeed`（高速版，响应快）
- **鉴权**：`Authorization: Bearer {MINIMAX_API_KEY}`

**System Prompt 设计**（让模型返回结构化 JSON）：
```
你是一个智能 Agent 助手。用户会发来各类问题或任务。
请以 JSON 格式回复，包含以下字段：
- thought：你对这个请求的分析和思考过程
- answer：最终给用户的回答

只返回 JSON，不要包含任何额外文字。
格式示例：
{"thought": "...", "answer": "..."}
```

### 3.3 MiniMax API 请求体格式

```json
{
  "model": "MiniMax-M2.7-highspeed",
  "messages": [
    { "role": "system", "content": "..." },
    { "role": "user",   "content": "用户输入内容" }
  ],
  "temperature": 1.0,
  "max_tokens": 2000
}
```

### 3.4 配置文件 application.yml

```yaml
server:
  port: 8080

minimax:
  api-key: ${MINIMAX_API_KEY:你的ApiKey}
  base-url: https://api.minimaxi.com/v1
  model: MiniMax-M2.7-highspeed
```

---

## 四、前端实现细节

单个 `index.html` 文件，包含所有 HTML + CSS + JS：

### 4.1 页面结构

```
┌─────────────────────────────────┐
│         Agent Demo              │
│                                 │
│  [输入框: 请输入你的问题...]      │
│  [提交按钮]                      │
│                                 │
│  ── 当前结果 ──                  │
│  输入：xxx                       │
│  思考：xxx（Agent 中间信息）      │
│  回答：xxx                       │
│                                 │
│  ── 历史记录 ──                  │
│  • [12:30] 帮我总结今天的任务     │
│  • [12:25] 今天天气怎么样         │
└─────────────────────────────────┘
```

### 4.2 加分项实现

| 加分项 | 实现方式 |
|--------|---------|
| Loading 状态 | 提交时按钮变为"处理中..."，禁用输入，显示旋转图标 |
| 错误处理 | catch 网络错误，后端返回非 200 时显示红色错误提示 |
| 历史记录 | JS 数组存储，每次请求成功后追加，sessionStorage 持久化 |
| 结构化展示 | 分三块展示：input / thought（浅蓝背景） / answer |
| 真实 LLM | 接入 MiniMax M2.7 |

---

## 五、实现步骤（执行顺序）

### Step 1：创建 DTO 类
- `AgentRequest.java`：`String input`
- `AgentResponse.java`：`String input`, `String thought`, `String answer`, `String error`

### Step 2：配置 application.yml
- 填入 MiniMax API Key 和 Base URL

### Step 3：实现 MiniMaxService
- 用 Hutool `HttpRequest.post()` 调用 MiniMax
- 解析返回 JSON，提取 `choices[0].message.content`
- 把 content（也是 JSON）解析为 thought + answer

### Step 4：实现 AgentController
- `@PostMapping("/api/agent")`
- 调用 MiniMaxService，返回 AgentResponse
- 加 `@CrossOrigin` 以防前端跨域问题

### Step 5：创建前端 index.html
- 布局 + 样式
- fetch 调用 `/api/agent`
- 渲染结果 + 历史记录

### Step 6：编写 README.md
- 运行方式、AI 工具使用说明、遇到的问题

---

## 六、关键注意事项

1. **API Key 安全**：Key 放在 `application.yml`，`.gitignore` 需要包含或使用环境变量，提交 GitHub 时用占位符替换
2. **MiniMax 返回格式**：模型有时可能不严格返回 JSON，需要做 fallback——如果解析失败，就把原始内容放到 `answer` 字段，`thought` 填"（解析失败，显示原始响应）"
3. **temperature 限制**：MiniMax 要求 temperature 在 `(0.0, 1.0]`，不能为 0，设为 0.7 或 1.0
4. **CORS**：前端和后端同端口（都在 8080），静态文件由 Spring Boot 托管，无跨域问题

---

## 七、README 内容规划

README 需要包含（题目要求）：

1. **使用了哪些 AI 工具**：Cursor（claude-4.6-sonnet），用于生成代码框架、调试
2. **如何使用 AI 工具**：描述 prompt 策略，如何逐步引导生成各模块
3. **哪些代码由 AI 生成**：Controller/Service 层框架由 AI 生成，System Prompt 设计和异常处理由人工调整
4. **遇到的问题**：MiniMax 返回内容不总是纯 JSON 的 fallback 处理
5. **如何运行**：`mvn spring-boot:run`，访问 `http://localhost:8080`

---

## 八、时间估算

| 任务 | 预计时间 |
|------|---------|
| 后端 DTO + Controller | 15 min |
| MiniMaxService 实现 | 20 min |
| 前端 index.html | 30 min |
| 联调测试 | 20 min |
| README 编写 | 15 min |
| **合计** | **~1.5 小时** |

---

## 九、下一步

确认计划后，开始按 Step 1 → Step 6 顺序编写代码。

需要你提供：
- **MiniMax API Key**（填入 application.yml）
