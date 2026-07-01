package com.demo.comicdrama.controller;

import com.demo.comicdrama.dto.ApiResponse;
import com.demo.comicdrama.entity.User;
import com.demo.comicdrama.mapper.UserMapper;
import com.demo.comicdrama.security.CurrentUserId;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserMapper userMapper;

    public UserController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping("/config")
    public ApiResponse<Map<String, Object>> getConfig(@CurrentUserId Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return ApiResponse.error(404, "用户不存在");

        Map<String, Object> data = new LinkedHashMap<>();
        String tKey = user.getTextApiKey();
        String iKey = user.getImageApiKey();
        String vKey = user.getVideoApiKey();
        data.put("hasKey", anyNotBlank(tKey, iKey, vKey));
        data.put("textKey", mask(tKey));
        data.put("textHasKey", isNotBlank(tKey));
        data.put("imageKey", mask(iKey));
        data.put("imageHasKey", isNotBlank(iKey));
        data.put("videoKey", mask(vKey));
        data.put("videoHasKey", isNotBlank(vKey));

        data.put("textProvider", nvl(tKey, user.getTextProvider(), "zhipu"));
        data.put("textBaseUrl", user.getTextBaseUrl() != null ? user.getTextBaseUrl() : "");
        data.put("textModel", user.getTextModel() != null ? user.getTextModel() : "");
        data.put("imageProvider", nvl(iKey, user.getImageProvider(), "zhipu-img"));
        data.put("imageModel", user.getImageModel() != null ? user.getImageModel() : "");
        data.put("videoProvider", nvl(vKey, user.getVideoProvider(), "zhipu-video"));
        data.put("videoModel", user.getVideoModel() != null ? user.getVideoModel() : "");
        return ApiResponse.success(data);
    }

    @PutMapping("/config")
    public ApiResponse<Map<String, String>> saveConfig(@RequestBody Map<String, Object> body,
                                                        @CurrentUserId Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) return ApiResponse.error(404, "用户不存在");

        // 三把 Key
        setIfPresent(body, "textKey", user::setTextApiKey);
        setIfPresent(body, "imageKey", user::setImageApiKey);
        setIfPresent(body, "videoKey", user::setVideoApiKey);
        // 文本配置
        setIfPresent(body, "textProvider", user::setTextProvider);
        setIfPresent(body, "textBaseUrl", user::setTextBaseUrl);
        setIfPresent(body, "textModel", user::setTextModel);
        // 图片配置
        setIfPresent(body, "imageProvider", user::setImageProvider);
        setIfPresent(body, "imageModel", user::setImageModel);
        // 视频配置
        setIfPresent(body, "videoProvider", user::setVideoProvider);
        setIfPresent(body, "videoModel", user::setVideoModel);

        userMapper.updateById(user);
        return ApiResponse.success(Map.of("message", "配置保存成功"));
    }

    private String mask(String key) {
        if (key == null || key.isBlank()) return "";
        if (key.length() <= 8) return "****";
        return key.substring(0, 4) + "****" + key.substring(key.length() - 4);
    }

    private boolean anyNotBlank(String... keys) {
        for (String k : keys) if (k != null && !k.isBlank()) return true;
        return false;
    }
    private boolean isNotBlank(String s) { return s != null && !s.isBlank(); }

    private String nvl(String key, String alternative, String def) {
        if (key != null && !key.isBlank()) return alternative != null ? alternative : def;
        return def;
    }

    @FunctionalInterface
    interface Setter { void set(String val); }
    private void setIfPresent(Map<String, Object> body, String key, Setter setter) {
        Object val = body.get(key);
        if (val instanceof String s && !s.isBlank()) setter.set(s.trim());
    }
}
