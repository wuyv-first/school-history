package com.school.history.controller;

import com.school.history.common.result.Result;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 系统健康检查接口（基础设施接口，非业务接口）。
 *
 * <p>用于验证工程可正常启动、统一返回体与接口文档链路是否通畅；
 * 后续可扩展为服务存活探针。</p>
 */
@Slf4j
@Tag(name = "00-系统健康检查", description = "验证服务是否正常启动")
@RestController
@RequestMapping("/api/public/health")
public class HealthController {

    /**
     * 健康检查。
     *
     * @return 服务名称、状态、当前服务器时间
     */
    @Operation(summary = "健康检查", description = "返回服务运行状态与服务器时间，无需登录")
    @GetMapping
    public Result<Map<String, Object>> health() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("application", "school-history");
        data.put("serverTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        return Result.ok("服务运行正常", data);
    }
}
