package com.example.agentdemo.controller;

import com.example.agentdemo.dto.AgentRequest;
import com.example.agentdemo.dto.AgentResponse;
import com.example.agentdemo.service.MiniMaxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Agent 接口控制器。
 *
 * 职责：接收 HTTP 请求 → 基础校验 → 调用 Service → 返回响应。
 * 不包含任何业务逻辑，业务逻辑全部在 MiniMaxService 里。
 */
@Slf4j
@RestController           // 声明这是一个 REST 控制器，方法返回值自动序列化为 JSON
@RequestMapping("/api")   // 所有接口的路径前缀是 /api
@RequiredArgsConstructor  // Lombok：自动生成包含 final 字段的构造函数，实现依赖注入
public class AgentController {

    // final + @RequiredArgsConstructor = 构造函数注入（比 @Autowired 字段注入更推荐）
    private final MiniMaxService miniMaxService;

    /**
     * POST /api/agent
     *
     * 接收用户输入，经过 Agent 处理后返回结构化结果。
     *
     * 请求体示例：{ "input": "帮我总结今天的任务" }
     * 响应体示例：{ "input": "...", "thought": "...", "answer": "..." }
     *
     * @param request  前端发来的 JSON 请求体，自动反序列化为 AgentRequest 对象
     * @return         包含 AgentResponse 的 HTTP 响应
     */
    @PostMapping("/agent")
    public ResponseEntity<AgentResponse> agent(@RequestBody AgentRequest request) {
        // 基础输入校验：空字符串或只有空格，直接返回 400 Bad Request
        if (request.getInput() == null || request.getInput().isBlank()) {
            return ResponseEntity.badRequest().body(
                    AgentResponse.builder().error("输入内容不能为空").build()
            );
        }

        log.info("收到 Agent 请求，input={}", request.getInput());

        // 调用 Service 层，执行真正的 AI 处理逻辑
        AgentResponse response = miniMaxService.chat(request.getInput());

        // ResponseEntity.ok() 会把 HTTP 状态码设置为 200，body 自动转成 JSON 返回
        return ResponseEntity.ok(response);
    }
}
