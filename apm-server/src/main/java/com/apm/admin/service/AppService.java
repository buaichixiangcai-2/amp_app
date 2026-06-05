package com.apm.admin.service;

import cn.hutool.core.util.StrUtil;
import com.apm.admin.entity.App;
import com.apm.admin.mapper.AppMapper;
import com.apm.common.constant.ErrorCode;
import com.apm.common.exception.BusinessException;
import com.apm.common.util.KeyGenerator;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 应用管理服务
 */
@Slf4j
@Service
public class AppService extends ServiceImpl<AppMapper, App> {

    private final PasswordEncoder passwordEncoder;

    @Value("${apm.aes.key}")
    private String aesKey;

    public AppService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 分页查询应用列表
     */
    public Page<App> listApps(String keyword, Integer status, int page, int size) {
        Page<App> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<App> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(keyword)) {
            wrapper.like(App::getName, keyword);
        }
        if (status != null) {
            wrapper.eq(App::getStatus, status);
        }
        wrapper.orderByDesc(App::getCreatedAt);

        Page<App> result = page(pageParam, wrapper);
        // 清除敏感信息
        result.getRecords().forEach(app -> {
            app.setSecretHash(null);
            app.setSecretEncrypted(null);
        });
        return result;
    }

    /**
     * 创建应用，返回明文 secret（仅此一次）
     */
    public Map<String, Object> createApp(String name, String description, Double sampleRate) {
        // 检查名称唯一
        LambdaQueryWrapper<App> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(App::getName, name);
        if (count(wrapper) > 0) {
            throw new BusinessException(3007, "应用名称已存在");
        }

        String appKey = KeyGenerator.generateAppKey();
        String appSecret = KeyGenerator.generateAppSecret();

        App app = new App();
        app.setName(name);
        app.setAppKey(appKey);
        app.setSecretHash(passwordEncoder.encode(appSecret));
        app.setSecretEncrypted(encryptAes(appSecret));
        app.setDescription(description);
        app.setStatus(1);
        app.setSampleRate(sampleRate != null ?
                java.math.BigDecimal.valueOf(sampleRate) : java.math.BigDecimal.ONE);
        app.setCreatedAt(LocalDateTime.now());

        save(app);

        Map<String, Object> result = new HashMap<>();
        result.put("id", app.getId());
        result.put("name", app.getName());
        result.put("app_key", appKey);
        result.put("app_secret", appSecret);
        result.put("description", app.getDescription());
        result.put("status", app.getStatus());
        result.put("sample_rate", app.getSampleRate());
        result.put("created_at", app.getCreatedAt());
        return result;
    }

    /**
     * 更新应用
     */
    public void updateApp(Long id, String name, String description, Double sampleRate, Integer status) {
        App app = getById(id);
        if (app == null) {
            throw new BusinessException(ErrorCode.APP_NOT_FOUND);
        }
        if (name != null) app.setName(name);
        if (description != null) app.setDescription(description);
        if (sampleRate != null) app.setSampleRate(java.math.BigDecimal.valueOf(sampleRate));
        if (status != null) app.setStatus(status);
        app.setUpdatedAt(LocalDateTime.now());
        updateById(app);
    }

    /**
     * 重置应用密钥
     */
    public Map<String, String> resetSecret(Long id) {
        App app = getById(id);
        if (app == null) {
            throw new BusinessException(ErrorCode.APP_NOT_FOUND);
        }
        String newSecret = KeyGenerator.generateAppSecret();
        app.setSecretHash(passwordEncoder.encode(newSecret));
        app.setSecretEncrypted(encryptAes(newSecret));
        app.setUpdatedAt(LocalDateTime.now());
        updateById(app);

        Map<String, String> result = new HashMap<>();
        result.put("app_key", app.getAppKey());
        result.put("app_secret", newSecret);
        return result;
    }

    /**
     * 根据 appKey 获取应用
     */
    public App getByAppKey(String appKey) {
        LambdaQueryWrapper<App> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(App::getAppKey, appKey);
        return getOne(wrapper);
    }

    /**
     * 解密获取 app_secret 明文（用于 HMAC 校验）
     */
    public String decryptSecret(String encryptedSecret) {
        return decryptAes(encryptedSecret);
    }

    /**
     * 更新心跳时间
     */
    public void updateHeartbeat(Long appId) {
        App app = getById(appId);
        if (app != null) {
            app.setLastHeartbeat(LocalDateTime.now());
            updateById(app);
        }
    }

    // ========== AES 加解密 ==========

    private String encryptAes(String text) {
        byte[] encrypted = doAes(Cipher.ENCRYPT_MODE, text.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encrypted);
    }

    private String decryptAes(String encryptedText) {
        byte[] decoded = Base64.getDecoder().decode(encryptedText);
        return new String(doAes(Cipher.DECRYPT_MODE, decoded), StandardCharsets.UTF_8);
    }

    private byte[] doAes(int mode, byte[] input) {
        try {
            SecretKeySpec keySpec = new SecretKeySpec(aesKey.getBytes(StandardCharsets.UTF_8), "AES");
            Cipher cipher = Cipher.getInstance("AES/ECB/PKCS5Padding");
            cipher.init(mode, keySpec);
            return cipher.doFinal(input);
        } catch (Exception e) {
            throw new RuntimeException("AES " + (mode == Cipher.ENCRYPT_MODE ? "加密" : "解密") + "失败", e);
        }
    }
}
