package com.apm.admin.service;

import cn.hutool.core.util.StrUtil;
import com.apm.admin.entity.User;
import com.apm.admin.mapper.UserMapper;
import com.apm.common.constant.ErrorCode;
import com.apm.common.exception.BusinessException;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * 用户管理服务
 */
@Slf4j
@Service
public class UserService extends ServiceImpl<UserMapper, User> {

    private final PasswordEncoder passwordEncoder;

    public UserService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * 分页查询用户列表
     */
    public Page<User> listUsers(String keyword, String role, int page, int size) {
        Page<User> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword)
                    .or().like(User::getEmail, keyword));
        }
        if (StrUtil.isNotBlank(role)) {
            wrapper.eq(User::getRole, role);
        }
        wrapper.orderByDesc(User::getCreatedAt);

        Page<User> result = page(pageParam, wrapper);
        // 清除密码哈希
        result.getRecords().forEach(u -> u.setPasswordHash(null));
        return result;
    }

    /**
     * 创建用户
     */
    public User createUser(String username, String email, String password, String role) {
        // 检查用户名唯一
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (count(wrapper) > 0) {
            throw new BusinessException(ErrorCode.USER_EXISTS);
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        user.setStatus(1);
        user.setCreatedAt(LocalDateTime.now());
        save(user);

        user.setPasswordHash(null);
        return user;
    }

    /**
     * 更新用户
     */
    public void updateUser(Long id, String email, String role, Integer status) {
        User user = getById(id);
        if (user == null) {
            throw new BusinessException(ErrorCode.APP_NOT_FOUND);
        }
        if (email != null) user.setEmail(email);
        if (role != null) user.setRole(role);
        if (status != null) user.setStatus(status);
        user.setUpdatedAt(LocalDateTime.now());
        updateById(user);
    }

    /**
     * 根据用户名查找
     */
    public User getByUsername(String username) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        return getOne(wrapper);
    }

    /**
     * 更新登录时间
     */
    public void updateLoginTime(Long userId) {
        User user = getById(userId);
        if (user != null) {
            user.setLastLoginAt(LocalDateTime.now());
            updateById(user);
        }
    }
}
