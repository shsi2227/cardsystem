package com.goods.controller;

import com.goods.entity.SysMenu;
import com.goods.entity.SysRole;
import com.goods.repo.SysMenuRepository;
import com.goods.repo.SysRoleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sys/roles")
@PreAuthorize("hasAuthority('system:role')")
public class SysRoleController {

    private final SysRoleRepository roleRepo;
    private final SysMenuRepository menuRepo;

    public SysRoleController(SysRoleRepository roleRepo, SysMenuRepository menuRepo) {
        this.roleRepo = roleRepo;
        this.menuRepo = menuRepo;
    }

    public record RoleVO(Long id, String roleName, String roleKey, String remark, List<Long> menuIds) {}

    public record RoleBody(String roleName, String roleKey, String remark, List<Long> menuIds) {}

    @GetMapping
    public List<RoleVO> list() {
        return roleRepo.findAll().stream().map(this::toVO).toList();
    }

    @GetMapping("/{id}/menus")
    public List<Long> roleMenus(@PathVariable Long id) {
        SysRole role = roleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "角色不存在"));
        return role.getMenus().stream().map(SysMenu::getId).sorted().toList();
    }

    @PostMapping
    public RoleVO create(@RequestBody RoleBody body) {
        if (body.roleName() == null || body.roleName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色名称不能为空");
        }
        if (body.roleKey() == null || body.roleKey().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色标识不能为空");
        }
        if (roleRepo.existsByRoleKey(body.roleKey().trim())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "角色标识已存在");
        }
        SysRole role = new SysRole();
        role.setRoleName(body.roleName().trim());
        role.setRoleKey(body.roleKey().trim());
        role.setRemark(body.remark());
        role.setMenus(loadMenus(body.menuIds()));
        return toVO(roleRepo.save(role));
    }

    @PutMapping("/{id}")
    public RoleVO update(@PathVariable Long id, @RequestBody RoleBody body) {
        SysRole role = roleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "角色不存在"));
        if (body.roleName() != null && !body.roleName().isBlank()) role.setRoleName(body.roleName().trim());
        if (body.remark() != null) role.setRemark(body.remark());
        if (body.menuIds() != null) role.setMenus(loadMenus(body.menuIds()));
        return toVO(roleRepo.save(role));
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(@PathVariable Long id) {
        SysRole role = roleRepo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "角色不存在"));
        if ("admin".equals(role.getRoleKey())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "内置角色不可删除");
        }
        roleRepo.deleteById(id);
        return Map.of("success", true);
    }

    private Set<SysMenu> loadMenus(List<Long> menuIds) {
        if (menuIds == null || menuIds.isEmpty()) return Set.of();
        return menuRepo.findAllById(menuIds).stream().collect(Collectors.toSet());
    }

    private RoleVO toVO(SysRole r) {
        List<Long> menuIds = r.getMenus().stream().map(SysMenu::getId).sorted().toList();
        return new RoleVO(r.getId(), r.getRoleName(), r.getRoleKey(), r.getRemark(), menuIds);
    }
}
