package com.goods.controller;

import com.goods.entity.SysUser;
import com.goods.repo.SysUserRepository;
import com.goods.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final SysUserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(SysUserRepository userRepo, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public record LoginRequest(String username, String password) {}

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody LoginRequest body) {
        SysUser user = userRepo.findByUsername(body.username())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        if (body.password() == null || !passwordEncoder.matches(body.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        String token = jwtUtil.generateToken(user.getUsername());
        Map<String, Object> result = buildAuthResult(user);
        result.put("token", token);
        return result;
    }

    /** 校验 token 并返回当前用户信息与权限（用于前端刷新时恢复登录态） */
    @GetMapping("/me")
    public Map<String, Object> me(Authentication auth) {
        SysUser user = userRepo.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "用户不存在"));
        return buildAuthResult(user);
    }

    private Map<String, Object> buildAuthResult(SysUser user) {
        List<String> perms = user.getRoles().stream()
                .flatMap(r -> r.getMenus().stream())
                .map(m -> m.getPerms())
                .distinct().sorted().toList();
        Map<String, Object> userInfo = new LinkedHashMap<>();
        userInfo.put("username", user.getUsername());
        userInfo.put("nickname", user.getNickname());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userInfo", userInfo);
        result.put("perms", perms);
        return result;
    }
}
