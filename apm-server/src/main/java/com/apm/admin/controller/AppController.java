package com.apm.admin.controller;

import com.apm.admin.entity.App;
import com.apm.admin.service.AppService;
import com.apm.common.response.R;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 应用管理控制器
 */
@RestController
@RequestMapping("/api/admin/apps")
public class AppController {

    private final AppService appService;

    public AppController(AppService appService) {
        this.appService = appService;
    }

    /**
     * 获取应用列表
     */
    @GetMapping
    public R<Page<App>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return R.ok(appService.listApps(keyword, status, page, size));
    }

    /**
     * 获取单个应用
     */
    @GetMapping("/{id}")
    public R<App> get(@PathVariable Long id) {
        App app = appService.getById(id);
        if (app == null) {
            return R.fail(3001, "应用不存在");
        }
        app.setSecretHash(null);
        app.setSecretEncrypted(null);
        return R.ok(app);
    }

    /**
     * 创建应用（返回 app_secret，仅此一次）
     */
    @PostMapping
    public R<Map<String, Object>> create(@RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        Double sampleRate = body.get("sample_rate") != null ?
                Double.parseDouble(body.get("sample_rate").toString()) : null;
        return R.ok(appService.createApp(name, description, sampleRate));
    }

    /**
     * 更新应用
     */
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        Double sampleRate = body.get("sample_rate") != null ?
                Double.parseDouble(body.get("sample_rate").toString()) : null;
        Integer status = body.get("status") != null ?
                Integer.parseInt(body.get("status").toString()) : null;
        appService.updateApp(id, name, description, sampleRate, status);
        return R.ok();
    }

    /**
     * 删除应用
     */
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        appService.removeById(id);
        return R.ok();
    }

    /**
     * 重置应用密钥
     */
    @PostMapping("/{id}/reset-secret")
    public R<Map<String, String>> resetSecret(@PathVariable Long id) {
        return R.ok(appService.resetSecret(id));
    }
}
