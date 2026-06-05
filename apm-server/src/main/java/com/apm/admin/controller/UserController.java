package com.apm.admin.controller;

import com.apm.admin.entity.User;
import com.apm.admin.service.UserService;
import com.apm.common.response.R;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户管理控制器
 */
@RestController
@RequestMapping("/api/admin/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public R<Page<User>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return R.ok(userService.listUsers(keyword, role, page, size));
    }

    @GetMapping("/{id}")
    public R<User> get(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) return R.fail(3001, "用户不存在");
        user.setPasswordHash(null);
        return R.ok(user);
    }

    @PostMapping
    public R<User> create(@RequestBody Map<String, String> body) {
        return R.ok(userService.createUser(
                body.get("username"),
                body.get("email"),
                body.get("password"),
                body.get("role")
        ));
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        userService.updateUser(id,
                (String) body.get("email"),
                (String) body.get("role"),
                body.get("status") != null ? Integer.parseInt(body.get("status").toString()) : null);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable Long id) {
        userService.removeById(id);
        return R.ok();
    }
}
