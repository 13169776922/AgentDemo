package com.example.agentdemo.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 后端返回给前端的响应体。
 *
 * 正常情况下的 JSON：
 * {
 *   "input":   "用户的原始输入",
 *   "thought": "Agent 的思考过程（从模型 JSON 中提取）",
 *   "answer":  "最终回答（从模型 JSON 中提取）",
 *   "error":   null
 * }
 *
 * 发生错误时的 JSON：
 * {
 *   "input":   "用户的原始输入（如果有的话）",
 *   "thought": null,
 *   "answer":  null,
 *   "error":   "错误原因描述"
 * }
 *
 * @Builder       支持链式构建：AgentResponse.builder().input("...").answer("...").build()
 * @NoArgsConstructor / @AllArgsConstructor  Jackson 反序列化需要无参构造，@Builder 需要全参构造
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentResponse {
    /** 用户的原始输入，原样返回，方便前端展示和历史记录追踪 */
    private String input;

    /** Agent 的思考过程（从模型返回的 JSON 中 thought 字段提取） */
    private String thought;

    /** Agent 给用户的最终回答（从模型返回的 JSON 中 answer 字段提取） */
    private String answer;

    /** 错误信息，正常时为 null；发生异常时填入原因，前端据此判断是否展示错误提示 */
    private String error;
}
