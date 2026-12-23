/* 文件说明：自动化测试：验证ContractHttpClient相关行为与边界约束。 */

package com.polyauth.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.StringJoiner;

/**
 * 共享契约测试的 HTTP 客户端，不依赖任何后端内部类型。
 */
final class ContractHttpClient {

    private final String baseUrl;
    private final HttpClient client;
    private final ObjectMapper objectMapper;

    /**
     * 使用目标后端 API 根地址创建客户端。
     */
    ContractHttpClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.objectMapper = new ObjectMapper();
    }

    /**
     * 登录并返回访问令牌。
     */
    String login(String username, String password, String systemCode) throws Exception {
        String body = objectMapper.createObjectNode()
                .put("username", username)
                .put("password", password)
                .putPOJO("systems", java.util.List.of(systemCode))
                .toString();
        Response response = send("POST", "/auth/login", null, body, "application/json");
        if (response.status() != 200) {
            throw new AssertionError("登录失败: " + response.status() + " " + response.body());
        }
        return objectMapper.readTree(response.body()).path("accessToken").asText();
    }

    /**
     * 获取目标数据并返回给调用方。
     */
    Response get(String path, String token) throws Exception {
        return send("GET", path, token, null, null);
    }

    /**
     * 封装 postEmpty 对应的辅助计算、转换或状态操作。
     */
    Response postEmpty(String path, String token) throws Exception {
        return send("POST", path, token, null, null);
    }

    /**
     * 封装 postForm 对应的辅助计算、转换或状态操作。
     */
    Response postForm(String path, String token, Map<String, String> form) throws Exception {
        return send("POST", withQuery(path, form), token, null, null);
    }

    /**
     * 封装 putForm 对应的辅助计算、转换或状态操作。
     */
    Response putForm(String path, String token, Map<String, String> form) throws Exception {
        return send("PUT", withQuery(path, form), token, null, null);
    }

    /**
     * 封装 putJson 对应的辅助计算、转换或状态操作。
     */
    Response putJson(String path, String token, String json) throws Exception {
        return send("PUT", path, token, json, "application/json");
    }

    /**
     * 封装 postJson 对应的辅助计算、转换或状态操作。
     */
    Response postJson(String path, String token, String json) throws Exception {
        return send("POST", path, token, json, "application/json");
    }

    /**
     * 封装 json 对应的辅助计算、转换或状态操作。
     */
    JsonNode json(Response response) throws Exception {
        return objectMapper.readTree(response.body());
    }

    /**
     * 封装 send 对应的辅助计算、转换或状态操作。
     */
    private Response send(String method, String path, String token, String body,
                          String contentType) throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(20))
                .header("Accept", "application/json")
                .header("X-Request-Id", "contract-" + System.nanoTime());
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (contentType != null) {
            builder.header("Content-Type", contentType);
        }
        if ("GET".equals(method)) {
            builder.GET();
        } else if ("POST".equals(method)) {
            builder.POST(body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else if ("PUT".equals(method)) {
            builder.PUT(body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8));
        } else {
            throw new IllegalArgumentException("不支持的 HTTP 方法: " + method);
        }
        HttpResponse<String> response = client.send(
                builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Response(response.statusCode(), response.body());
    }

    /**
     * 把查询参数编码并追加到请求路径。
     */
    private String withQuery(String path, Map<String, String> form) {
        if (form == null || form.isEmpty()) {
            return path;
        }
        StringJoiner query = new StringJoiner("&");
        for (Map.Entry<String, String> entry : form.entrySet()) {
            if (entry.getValue() != null) {
                query.add(encode(entry.getKey()) + "=" + encode(entry.getValue()));
            }
        }
        return query.length() == 0 ? path : path + "?" + query;
    }

    /**
     * 对请求参数进行 URL 编码，保证参数能够安全传输。
     */
    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * HTTP 响应快照。
     *
     * @param status HTTP 状态码
     * @param body   响应体
     */
    record Response(int status, String body) {
    }
}
