package com.lhs.helperchange.security;

import com.lhs.helperchange.common.result.ResultCodeEnum;
import com.lhs.helperchange.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * 登录失败限流（单实例内存实现）。
 * <p>按 {@code username|ip} 维度统计，窗口内失败达到上限后拒绝登录请求。
 * 与项目「不引入 Redis/Session」的取舍一致，单实例部署足够。</p>
 */
@Service
public class LoginAttemptService {

    private static final int MAX_FAILS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(15);
    /** key 数量上限，防止随机用户名刷登录造成慢速内存增长 */
    private static final int MAX_KEYS = 10_000;

    private final Map<String, Deque<Instant>> fails = new ConcurrentHashMap<>();

    public void assertAllowed(String key) {
        Deque<Instant> deque = fails.get(key);
        if (deque == null) {
            return;
        }
        Instant threshold = Instant.now().minus(WINDOW);
        synchronized (deque) {
            while (!deque.isEmpty() && deque.peekFirst().isBefore(threshold)) {
                deque.pollFirst();
            }
            if (deque.size() >= MAX_FAILS) {
                throw new BusinessException(ResultCodeEnum.ILLEGAL_REQUEST.getCode(),
                        "尝试过于频繁，请 15 分钟后再试");
            }
        }
    }

    public void recordFailure(String key) {
        fails.computeIfAbsent(key, k -> new ConcurrentLinkedDeque<>()).addLast(Instant.now());
        if (fails.size() > MAX_KEYS) {
            int overflow = fails.size() - MAX_KEYS;
            fails.keySet().stream().limit(overflow).forEach(fails::remove);
        }
    }

    public void clear(String key) {
        fails.remove(key);
    }
}
