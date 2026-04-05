# Agent Demo

一个基于 **Spring Boot + MiniMax M2.7** 的最小可用 Agent Web 应用，模拟完整的用户请求处理流程（输入 → Agent 处理 → 返回结构化结果）。

---

## 功能特性

| 功能 | 说明 |
|------|------|
| 智能对话 | 接入 MiniMax M2.7 大语言模型，处理真实用户输入 |
| 结构化输出 | 返回 `input`（原始输入）、`thought`（Agent 思考过程）、`answer`（最终回答） |
| Loading 状态 | 提交时按钮变为"处理中..."，显示旋转动画，输入框禁用防止重复提交 |
| 错误处理 | 网络异常、API 错误、解析失败均有友好提示，不会白屏 |
| 历史记录 | 会话内保存最近 20 条记录，点击可复现结果，支持一键清空 |
| 结构化展示 | 思考过程与最终回答分区展示，突出 Agent 中间推理过程 |
| 快捷键 | 支持 `Ctrl + Enter` 快速提交 |

---

## 如何运行

> **application.yml文件的 API Key 必须填写，不能暴露在github公开仓库，我在邮件里面发给HR了**

### 前置环境要求

运行本项目需要 **Java 17 或以上版本**。

**如何确认是否已安装 Java？**

打开终端（Windows 搜索"cmd"，Mac 打开"终端"），输入：
```bash
java -version
```

若输出类似 `openjdk version "17.0.x"` 则已满足要求。  
若提示"命令未找到"，请参考下方安装说明。

**Java 安装方式：**

网上搜索安装JDK17，有一大堆教程，就不在这里写了

安装时选择对应操作系统的安装包，一路下一步即可，**安装后重新打开终端**再验证。

---
### 方式一：IDEA 直接运行

用 IntelliJ IDEA 打开 `agentDemo` 目录，找到：

```
src/main/java/com/example/agentdemo/AgentDemoApplication.java
```

点击 `main` 方法旁边的绿色三角形 ▶ 运行即可。

然后浏览器访问 **http://localhost:9090**。

---

### 方式二：源码编译运行

如果希望查看源码并自己编译，还需要安装 **Maven 3.6+**。

```bash
# 1. 进入项目根目录（pom.xml 所在目录）
cd agentDemo

# 2. 编译并启动
mvn spring-boot:run
```

同样访问 **http://localhost:9090**。

---

### 方式三：内置 JDK 一键启动（无需提前安装 Java）
如果本机没有 Java 环境，可以找我拿打包好的jar包和JDK17环境的整个包，里面已内置 JDK 17 和打包好的应用，可以一键启动**无需任何安装**。
```
jar/
├── jdk-17.0.10+7/   ← 内置 JDK 17，无需安装
├── agentDemo.jar    ← 打包好的应用
├── 启动.bat         ← Windows 一键启动脚本

```
进入 `jar/` 目录，直接双击 `启动.bat`，或在该目录下打开 cmd 执行：
```bat
启动.bat
```

### 常见问题

**Q：端口 9090 被占用怎么办？**  
修改 `src/main/resources/application.yml` 中的 `server.port` 为其他端口（如 9091），重启即可。

**Q：启动后浏览器显示空白/连接失败？**  
确认终端日志没有报错，并且端口号和浏览器地址一致。

**Q：提交问题后报错"API 调用失败"？**  
检查网络是否可以访问境外 API（需要能访问 minimaxi.com）。

---

## 项目结构

```
agentDemo/
├── src/main/
│   ├── java/com/example/agentdemo/
│   │   ├── AgentDemoApplication.java  # Spring Boot 启动类
│   │   ├── controller/
│   │   │   └── AgentController.java   # POST /api/agent 接口
│   │   ├── service/
│   │   │   └── MiniMaxService.java    # 调用 MiniMax API 的核心逻辑
│   │   └── dto/
│   │       ├── AgentRequest.java      # 请求体 DTO
│   │       └── AgentResponse.java     # 响应体 DTO
│   └── resources/
│       ├── application.yml            # 配置文件（端口、API Key、模型名）
│       └── static/
│           └── index.html             # 前端单页面（HTML + CSS + JS）
└── pom.xml                            # Maven 依赖管理
```

---

## API 接口说明

### POST `/api/agent`

**请求体：**
```json
{ "input": "帮我总结今天的工作计划" }
```

**成功响应：**
```json
{
  "input": "帮我总结今天的工作计划",
  "thought": "用户希望对今天的工作计划做一个总结，我需要结构化地梳理任务内容",
  "answer": "今天的工作计划可以从以下几个维度来总结：……"
}
```

**错误响应：**
```json
{
  "input": "...",
  "error": "API 调用失败，状态码：401"
}
```

---

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.5.13（Java 17） |
| HTTP 工具 | Hutool 5.8.25（调用 MiniMax API） |
| 代码简化 | Lombok |
| 前端 | 原生 HTML + CSS + JavaScript（无框架） |
| LLM | MiniMax M2.7（OpenAI 兼容接口） |

---

## AI 工具使用说明

> 以下内容为题目要求的 README 必含项。

### 1. 使用了哪些 AI 工具

- **Cursor**（内置 claude-4.6-sonnet 模型）：贯穿整个开发过程的主要 AI 编程工具

### 2. 如何使用 AI 工具完成这个任务

整体采用"人机协作"的方式，AI 负责代码生成，我负责决策和验证：

1. **需求拆解**：把面试题目原文输入 Cursor，让 AI 分析功能要求和加分项，输出 `PLAN.md` 实现计划，明确技术选型和执行步骤
2. **技术选型讨论**：与 AI 讨论是否引入 Spring AI 框架，AI 分析了 Spring Boot 版本兼容风险后建议直接 HTTP 调用，我认可后采纳
3. **代码逐模块生成**：按计划顺序，每次告知 AI 要实现哪个模块，AI 生成代码，我审阅后决定是否采用或要求修改
4. **问题定位与修复**：运行中遇到问题时，把报错信息、日志、实际响应体粘贴给 AI 分析，AI 给出修复方案
5. **文档生成**：README 框架由 AI 生成，我补充了实际遇到的问题和具体运行说明

### 3. 哪些代码主要由 AI 生成，我做了哪些修改

| 文件 | AI 生成比例 | 我的调整 |
|------|------------|---------|
| `MiniMaxService.java` | ~90% | 调整 System Prompt 措辞；增加 `<think>` 标签和 markdown 代码块的清理逻辑（AI 首版没有处理这两种情况） |
| `AgentController.java` | ~100% | 无 |
| `AgentRequest/Response.java` | ~100% | 无 |
| `index.html` | ~85% | 调整配色和 Loading 动画细节；增加 `Ctrl+Enter` 快捷键 |
| `application.yml` | ~100% | 填入真实 API Key，修改端口为 9090 |
| `pom.xml` | 修复为主 | AI 识别并修复了 Spring Boot 4.x 的依赖名称在 3.x 中不兼容的问题 |
| `README.md` | ~70% | 补充运行方式说明、常见问题、AI 工具使用的真实过程描述 |

### 4. 实现过程中遇到的问题及解决方式

**问题 1：Spring Boot 版本导致依赖名称不兼容**

IDEA 初始化时误选了 Spring Boot 4.0.5，生成的 `pom.xml` 里依赖名是 `spring-boot-starter-webmvc`，在 3.x 中该依赖叫 `spring-boot-starter-web`，直接导致项目无法启动。  
解决：将版本降级到 3.5.13，同步修正依赖名称。

**问题 2：MiniMax M2.7 的响应内容不是纯 JSON**

实际调用后发现模型返回的 `content` 字段包含两部分：
- `<think>...</think>` 标签包裹的内部推理草稿（模型的"思维链"）
- 后面才是我们要的 JSON 内容

首版代码直接 `JSONUtil.parseObj(content)` 必然失败。  
解决：在解析前先用正则 `replaceAll("(?s)<think>.*?</think>", "")` 清除思维链，再做 JSON 解析；若仍失败则把原始内容作为 `answer` 返回，保证不丢失数据。

**问题 3：端口 8080 容易被占用**

本机开发时 8080 端口频繁被其他服务占用（Tomcat、其他项目等），导致启动报错 `Port 8080 already in use`。  
解决：改为 9090 端口，并在 README 说明如何修改端口。

### 5. 如何运行项目

见上方「如何运行」章节，提供了源码编译、IDEA 、jDK+Jar包运行3种方式，注意：JDK17环境是必须需要的