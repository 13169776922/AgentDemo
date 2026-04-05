package com.example.agentdemo.dto;

import lombok.Data;

/**
 * 前端发送给后端的请求体。
 *
 * 前端 fetch 发送的 JSON：{ "input": "用户输入的内容" }
 * Spring Boot 会自动把这个 JSON 反序列化为这个对象。
 *
 * @Data 是 Lombok 注解，自动生成 getter、setter、toString、equals、hashCode。
 */
@Data
public class AgentRequest {
    /** 用户在输入框中输入的内容 */
    private String input;
}
