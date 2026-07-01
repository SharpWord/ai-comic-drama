package com.demo.comicdrama.service.ai;

import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * API 调用助手 —— 限速 + 指数退避重试。
 * 每个用户独立限速（按 API Key 分桶），避免 429 错误。
 */
public class ApiCallHelper {

    private static final Logger log = LoggerFactory.getLogger(ApiCallHelper.class);

    /** 每两次调用之间的最小间隔（毫秒） */
    private static final long MIN_INTERVAL_MS = 2000;
    /** 最大重试次数 */
    private static final int MAX_RETRIES = 3;
    /** 基础退避时间（毫秒） */
    private static final long BASE_BACKOFF_MS = 3000;

    /** 每个 API Key 上次调用时间 */
    private static final ConcurrentHashMap<String, AtomicLong> lastCallMap = new ConcurrentHashMap<>();

    /**
     * 带限速和重试的 POST 请求。
     * @param url       API 地址
     * @param apiKey    用于限速分桶的 Key
     * @param body      JSON 请求体
     * @param timeout   超时毫秒
     * @return 响应体字符串
     */
    public static String postWithRetry(String url, String apiKey, String body, int timeout) throws Exception {
        return executeWithRetry(() -> {
            rateLimit(apiKey);
            HttpResponse resp = HttpRequest.post(url)
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .body(body)
                    .timeout(timeout)
                    .execute();
            if (resp.getStatus() == 429) {
                throw new RateLimitException("触发限流 429");
            }
            return new ApiResponse(resp.getStatus(), resp.body());
        });
    }

    /**
     * 带限速和重试的 GET 请求。
     */
    public static String getWithRetry(String url, String apiKey, int timeout) throws Exception {
        return executeWithRetry(() -> {
            rateLimit(apiKey);
            HttpResponse resp = HttpRequest.get(url)
                    .header("Authorization", "Bearer " + apiKey)
                    .timeout(timeout)
                    .execute();
            if (resp.getStatus() == 429) {
                throw new RateLimitException("触发限流 429");
            }
            return new ApiResponse(resp.getStatus(), resp.body());
        });
    }

    /**
     * 重试逻辑：指数退避，最多重试 3 次。
     */
    private static String executeWithRetry(SupplierWithException<ApiResponse> callable) throws Exception {
        Exception lastException = null;
        for (int attempt = 0; attempt <= MAX_RETRIES; attempt++) {
            try {
                ApiResponse resp = callable.get();
                if (resp.status == 200) {
                    return resp.body;
                }
                if (resp.status == 429) {
                    long waitMs = BASE_BACKOFF_MS * (long) Math.pow(2, attempt);
                    log.warn("触发限流，第{}次重试，等待{}ms", attempt + 1, waitMs);
                    Thread.sleep(waitMs);
                    continue;
                }
                // 其他错误直接抛
                throw new RuntimeException("API 错误 HTTP " + resp.status + ": " + resp.body);
            } catch (RateLimitException e) {
                lastException = e;
                long waitMs = BASE_BACKOFF_MS * (long) Math.pow(2, attempt);
                log.warn("限流重试 {}/{}，等待{}ms", attempt + 1, MAX_RETRIES, waitMs);
                Thread.sleep(waitMs);
            } catch (Exception e) {
                if (attempt >= MAX_RETRIES) {
                    lastException = e;
                    break;
                }
                long waitMs = BASE_BACKOFF_MS * (long) Math.pow(2, attempt);
                log.warn("请求失败 {}/{}，等待{}ms后重试: {}", attempt + 1, MAX_RETRIES, waitMs, e.getMessage());
                Thread.sleep(waitMs);
                lastException = e;
            }
        }
        throw new RuntimeException("API 调用失败（已重试" + MAX_RETRIES + "次）: " +
                (lastException != null ? lastException.getMessage() : "未知错误"));
    }

    /**
     * 限速：确保本次调用和上次调用至少间隔 MIN_INTERVAL_MS
     */
    private static void rateLimit(String apiKey) {
        AtomicLong lastCall = lastCallMap.computeIfAbsent(apiKey, k -> new AtomicLong(0));
        long now = System.currentTimeMillis();
        long prev = lastCall.get();
        long elapsed = now - prev;
        if (elapsed < MIN_INTERVAL_MS) {
            try {
                long sleepMs = MIN_INTERVAL_MS - elapsed;
                log.debug("限速等待 {}ms", sleepMs);
                Thread.sleep(sleepMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        lastCall.set(System.currentTimeMillis());
    }

    /** 内部响应包装 */
    private record ApiResponse(int status, String body) {}

    /** 限流异常，用于触发重试 */
    private static class RateLimitException extends Exception {
        RateLimitException(String msg) { super(msg); }
    }

    /** 允许抛受检异常的函数式接口 */
    @FunctionalInterface
    private interface SupplierWithException<T> {
        T get() throws Exception;
    }
}
