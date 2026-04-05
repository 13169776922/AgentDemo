# MiniMax API 请求与响应格式说明

---

## 一、请求体为什么这样写？

请求体格式来自 **OpenAI Chat Completions API 规范**。  
MiniMax 声明自己兼容 OpenAI 接口，所以完全按照 OpenAI 的格式来发请求就可以直接用。

```json
{
  "model": "MiniMax-M2.7",
  "temperature": 1,
  "max_tokens": 2000,
  "messages": [
    { "role": "system", "content": "..." },
    { "role": "user",   "content": "今天是什么日期？" }
  ]
}
```

---

## 二、`messages` 数组里的 `role` 是什么意思？

`messages` 是一段**对话历史**，每条消息必须说明它是"谁说的"，这就是 `role` 字段。

| role 值 | 含义 | 类比 |
|---------|------|------|
| `system` | 给模型的**幕后指令**，用于设定角色、规定输出格式、约束行为 | 导演给演员的台本要求 |
| `user` | **用户说的话**，即本次要处理的输入 | 观众提的问题 |
| `assistant` | **模型上一轮的回复**，多轮对话时用于传递上下文 | 演员上一句的台词 |

### 具体到我们的代码

```json
{ "role": "system", "content": "你是一个智能 Agent 助手...只返回 JSON..." }
```
这条是**幕后指令**：告诉模型它的身份是 Agent 助手，并且**必须**以 JSON 格式回复。

```json
{ "role": "user", "content": "今天是什么日期？是几点钟现在？" }
```
这条是**用户的实际问题**，就是前端输入框里输入的内容。

> **为什么不直接在 user 里写格式要求？**  
> 技术上可以，但 system 的优先级更高，模型更"服从"，格式约束放 system 效果更稳定。

---

## 三、响应体各字段解释

你收到的完整响应：

```json
{
  "id": "061ffa7e1a8cf8832eaad0eed8650a43",
  "choices": [
    {
      "finish_reason": "stop",
      "index": 0,
      "message": {
        "content": "<think>...</think>\n\n{\"thought\": \"...\", \"answer\": \"...\"}",
        "role": "assistant",
        "name": "MiniMax AI",
        "audio_content": ""
      }
    }
  ],
  "created": 1775290238,
  "model": "MiniMax-M2.7",
  "object": "chat.completion",
  "usage": {
    "total_tokens": 273,
    "prompt_tokens": 124,
    "completion_tokens": 149,
    "completion_tokens_details": {
      "reasoning_tokens": 55
    }
  },
  "base_resp": {
    "status_code": 0,
    "status_msg": ""
  }
}
```

### 逐字段说明

| 字段路径 | 含义 |
|---------|------|
| `id` | 本次请求的唯一 ID，用于日志追踪 |
| `choices` | 模型的回复列表（一般只有一个，`n=1`） |
| `choices[0].finish_reason` | 模型停止的原因：`stop` = 正常结束；`length` = 超过 max_tokens 被截断 |
| `choices[0].index` | 第几个回复，从 0 开始 |
| `choices[0].message.role` | 固定是 `assistant`，表示这是模型说的话 |
| `choices[0].message.content` | **核心！模型实际输出的文字内容** |
| `created` | Unix 时间戳，表示响应生成的时间 |
| `model` | 实际使用的模型名称 |
| `usage.prompt_tokens` | 输入消耗的 Token 数（system + user 的文字长度） |
| `usage.completion_tokens` | 输出消耗的 Token 数（模型回复的文字长度） |
| `usage.total_tokens` | 总消耗，按这个计费 |
| `usage.completion_tokens_details.reasoning_tokens` | M2.7 特有：内部"思考链"消耗的 Token 数 |
| `base_resp.status_code` | MiniMax 自定义的业务状态码，`0` = 成功 |
| `base_resp.status_msg` | 业务错误信息，成功时为空字符串 |

---

## 四、`content` 里为什么有 `<think>` 标签？

```
<think>
用户问今天是什么日期，现在是几点钟。我需要以JSON格式回复...
</think>

{"thought": "...", "answer": "..."}
```

这是 **MiniMax M2.7 的 Interleaved Thinking（交错思维链）特性**：

- `<think>...</think>` 之间是模型**内部的推理过程**，是模型"自言自语"的草稿，不应该展示给用户
- `</think>` 之后才是模型真正要输出的内容，也就是我们需要的 JSON

我们的代码在 `parseResponse()` 里取的是 `content` 字段，模型输出的 `<think>` 块混在里面。  
**目前的清理逻辑**是剥除 markdown 代码块（` ```json ``` `），但没有专门处理 `<think>` 标签。

实际运行发现能正常解析，原因是：`<think>` 块结束后有一个空行，`JSONUtil.parseObj()` 会找到第一个 `{` 开始解析，自动忽略前面的 `<think>` 文本。但为了更健壮，可以在清理步骤加一行：

```java
// 去掉 <think>...</think> 内部推理块
cleaned = cleaned.replaceAll("(?s)<think>.*?</think>", "").trim();
```

---

## 五、整体调用流程图

```
前端 index.html
     │
     │  POST /api/agent  {"input": "今天是什么日期？"}
     ▼
AgentController.java
     │  调用
     ▼
MiniMaxService.java
     │  构造 messages（system + user）
     │  POST https://api.minimaxi.com/v1/chat/completions
     ▼
MiniMax M2.7 模型
     │  返回 choices[0].message.content
     ▼
MiniMaxService.parseResponse()
     │  提取 content → 清理 → JSON 解析 → thought + answer
     ▼
AgentController 返回
     │  {"input":..., "thought":..., "answer":...}
     ▼
前端渲染结果
```

---

## 六、Token 是什么？

Token 是模型处理文字的**最小单位**，不等于字或词：
- 英文大约每 4 个字符 = 1 Token
- 中文大约每 1~2 个汉字 = 1 Token

本次请求消耗了 273 个 Token，MiniMax 按 Token 数计费。  
`reasoning_tokens: 55` 是模型内部思考链的 Token，同样计费。
