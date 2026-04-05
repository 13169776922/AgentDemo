package com.example.agentdemo.service;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.example.agentdemo.dto.AgentResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MiniMaxService {

    // 从 application.yml 中读取配置，这样 API Key 等敏感信息不需要硬编码在代码里
    @Value("${minimax.api-key}")
    private String apiKey;

    @Value("${minimax.base-url}")
    private String baseUrl;

    @Value("${minimax.model}")
    private String model;

    /**
     * System Prompt（系统指令）：给模型的幕后指令。
     *
     * 类比：这是导演给演员的台本要求，用户看不到，但模型必须遵守。
     * 这里要求模型：
     *   1. 角色定位：智能 Agent 助手
     *   2. 输出格式：严格返回 JSON，包含 thought 和 answer 两个字段
     *   3. 格式约束：不要加任何额外文字或代码块标记
     *
     * 使用 Java 15+ 的文本块语法（三引号）来写多行字符串，更清晰。
     */
    private static final String SYSTEM_PROMPT = """
            你是一个智能 Agent 助手。用户会发来各类问题或任务。
            请严格以 JSON 格式回复，包含以下两个字段：
            - thought：你对这个请求的分析和思考过程（中文）
            - answer：最终给用户的回答（中文）
            
            只返回 JSON 对象本身，不要包含任何额外文字、代码块标记或换行前缀。
            格式示例：{"thought": "用户在询问天气情况，需要提供天气信息", "answer": "很抱歉，我无法获取实时天气，建议您查看天气预报应用。"}
            """;

    /**
     * 主入口方法：接收用户输入，调用 MiniMax API，返回结构化 AgentResponse。
     */
    public AgentResponse chat(String userInput) {
        // 1. 把用户输入组装成符合 OpenAI 规范的请求体 JSON 字符串
        String requestBody = buildRequestBody(userInput);
        log.info("调用 MiniMax API，model={}, input={}", model, userInput);

        try {
            // 2. 用 Hutool 的 HttpRequest 发送 POST 请求
            //    - header("Authorization", "Bearer " + apiKey)：API 鉴权，固定格式 "Bearer 你的key"
            //    - body(requestBody)：请求体是上面构造的 JSON 字符串
            //    - timeout(30000)：最长等待 30 秒，超时则抛异常
            HttpResponse response = HttpRequest.post(baseUrl + "/chat/completions")
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(requestBody)
                    .timeout(30000)
                    .execute();

            // 3. 检查 HTTP 状态码，非 2xx 说明请求失败（如 401 鉴权失败、429 限流等）
            if (!response.isOk()) {
                log.error("MiniMax API 返回错误，statusCode={}, body={}", response.getStatus(), response.body());
                return AgentResponse.builder()
                        .input(userInput)
                        .error("API 调用失败，状态码：" + response.getStatus())
                        .build();
            }

            // 4. HTTP 请求成功，解析响应体
            return parseResponse(userInput, response.body());

        } catch (Exception e) {
            // 网络超时、DNS 解析失败等底层异常
            log.error("调用 MiniMax API 异常", e);
            return AgentResponse.builder()
                    .input(userInput)
                    .error("网络请求异常：" + e.getMessage())
                    .build();
        }
    }

    /**
     * 构造符合 OpenAI Chat Completions 规范的请求体。
     *
     * messages 数组是对话历史，每条消息有 role（谁说的）和 content（说了什么）：
     *   - system：幕后指令，告诉模型如何行为（用户看不到）
     *   - user：用户说的话（本次输入）
     *   - assistant：模型之前说的话（多轮对话时需要传）
     *
     * 本项目是单轮对话，所以只有 system + user 两条。
     */
    private String buildRequestBody(String userInput) {
        JSONObject body = new JSONObject();
        body.set("model", model);                // 使用的模型名称
        body.set("temperature", 1.0);            // 创造性参数：0=保守，1=有创意；MiniMax 要求必须在 (0, 1]
        body.set("max_tokens", 2000);            // 模型最多输出多少 Token（约 1000 个汉字）

        JSONArray messages = new JSONArray();

        // 第一条：system 指令（设定模型角色和输出格式）
        JSONObject systemMsg = new JSONObject();
        systemMsg.set("role", "system");
        systemMsg.set("content", SYSTEM_PROMPT);
        messages.add(systemMsg);

        // 第二条：user 输入（前端传进来的用户问题）
        JSONObject userMsg = new JSONObject();
        userMsg.set("role", "user");
        userMsg.set("content", userInput);
        messages.add(userMsg);

        body.set("messages", messages);
        return body.toString();
    }

    /**
     * 解析 MiniMax 返回的响应体，提取 thought 和 answer。
     *
     * MiniMax M2.7 的响应结构（OpenAI 兼容格式）：
     * {
     *   "choices": [{
     *     "message": {
     *       "content": "<think>内部推理...</think>\n\n{\"thought\":\"...\",\"answer\":\"...\"}"
     *     }
     *   }],
     *   "usage": { "total_tokens": 273 }
     * }
     *
     * content 字段里可能包含：
     *   1. <think>...</think> 标签：M2.7 的内部推理链，不展示给用户
     *   2. ```json ... ``` 标签：有时模型会加 markdown 代码块标记
     *   3. 目标 JSON：{"thought": "...", "answer": "..."}
     */
    private AgentResponse parseResponse(String userInput, String responseBody) {
        try {
            // 从 choices[0].message.content 取出模型的实际输出文字
            JSONObject json = JSONUtil.parseObj(responseBody);
            String content = json.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getStr("content");

            log.info("MiniMax 原始响应 content={}", content);

            // --- 清理步骤：去除不需要的包装内容，只留 JSON ---

            String cleaned = content.trim();

            // 去掉 M2.7 的内部思维链标签 <think>...</think>
            // (?s) 表示 . 可以匹配换行符，.*? 是非贪婪匹配（匹配最短的那段）
            cleaned = cleaned.replaceAll("(?s)<think>.*?</think>", "").trim();

            // 去掉模型可能添加的 markdown 代码块标记（```json 和 ```）
            if (cleaned.startsWith("```")) {
                cleaned = cleaned.replaceAll("^```[a-z]*\\n?", "").replaceAll("```$", "").trim();
            }

            // --- 解析 JSON，提取 thought 和 answer ---
            try {
                JSONObject result = JSONUtil.parseObj(cleaned);
                return AgentResponse.builder()
                        .input(userInput)
                        .thought(result.getStr("thought", ""))
                        .answer(result.getStr("answer", cleaned))
                        .build();
            } catch (Exception parseEx) {
                // 极少数情况：模型没有严格按 JSON 格式返回
                // Fallback：把原始内容整体作为 answer，不丢失信息
                log.warn("content 非标准 JSON，直接作为 answer 返回，content={}", cleaned);
                return AgentResponse.builder()
                        .input(userInput)
                        .thought("（模型未返回结构化思考过程）")
                        .answer(content)
                        .build();
            }

        } catch (Exception e) {
            log.error("解析 MiniMax 响应失败，body={}", responseBody, e);
            return AgentResponse.builder()
                    .input(userInput)
                    .error("响应解析失败：" + e.getMessage())
                    .build();
        }
    }
}
