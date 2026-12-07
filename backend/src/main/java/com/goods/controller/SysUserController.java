package com.goods.controller;

import com.goods.entity.SysRole;
import com.goods.entity.SysUser;
import com.goods.repo.SysRoleRepository;
import com.goods.repo.SysUserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sys/users")
@PreAuthorize("hasAuthority('system:user')")
public class SysUserController {

    private final SysUserRepository userRepo;
    private final SysRoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;

    public SysUserController(SysUserRepository userRepo, SysRoleRepository roleRepo, PasswordEncoder passwordEncoder) {
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.passwordEncoder = passwordEncoder;
    }

    public record UserVO(Long id, String username, String nickname, Integer status,
                         List<Long> roleIds, List<String> roleNames, String createdAt) {}

    public record UserBody(String username, String password, String nickname, Integer status, List<Long> roleIds) {}

    @GetMapping
    public List<UserVO> list() {
        return userRepo.findAll().stream().map(this::toVO).toList();
    }

    @PostMapping
    public UserVO create(@RequestBody UserBody body) {
        if (body.username() == null || body.username().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名不能为空");
        }
        if (userRepo.existsByUsername(body.username().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "用户名已存在");
        }
        SysUser user = new SysUser();
        user.setUsername(body.username().trim());
        user.setNickname(body.nickname());
        user.setStatus(body.status() == null ? 1 : body.status());
        user.setPassword(passwordEncoder.encode(defaultPwd(body.password())));
        user.setRoles(loadRoles(body.roleIds()));
        return toVO(userRepo.save(user));
    }

    @PutMapping("/{id}")
    public UserVO update(@PathVariable Long id, @RequestBody UserBody body) {
        SysUser user = userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        if (body.nickname() != null) user.setNickname(body.nickname());
        if (body.status() != null) user.setStatus(body.status());
        if (body.roleIds() != null) user.setRoles(loadRoles(body.roleIds()));
        return toVO(userRepo.save(user));
    }

    @PostMapping("/{id}/reset-password")
    public Map<String, Object> resetPassword(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        SysUser user = userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        String rawPwd = (body == null || body.get("password") == null || body.get("password").isBlank())
                ? "123456" : body.get("password");
        user.setPassword(passwordEncoder.encode(rawPwd));
        userRepo.save(user);
        return Map.of("success", true);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        SysUser user = userRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "用户不存在"));
        if ("admin".equals(user.getUsername())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "内置管理员不可删除");
        }
        userRepo.deleteById(id);
        return Map.of("success", true);
    }

    private String defaultPwd(String pwd) {
        return (pwd == null || pwd.isBlank()) ? "123456" : pwd;
    }

    private Set<SysRole> loadRoles(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) return Set.of();
        return roleRepo.findAllById(roleIds).stream().collect(Collectors.toSet());
    }

    private UserVO toVO(SysUser u) {
        List<Long> roleIds = u.getRoles().stream().map(SysRole::getId).sorted().toList();
        List<String> roleNames = u.getRoles().stream().map(SysRole::getRoleName).sorted().toList();
        return new UserVO(u.getId(), u.getUsername(), u.getNickname(), u.getStatus(),
                roleIds, roleNames, u.getCreatedAt() == null ? null : u.getCreatedAt().toString());
    }
}
