package com.goods.config;

import com.goods.entity.SysMenu;
import com.goods.entity.SysRole;
import com.goods.entity.SysUser;
import com.goods.repo.SysMenuRepository;
import com.goods.repo.SysRoleRepository;
import com.goods.repo.SysUserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/** 首次启动时预置权限点、角色与管理员账号 */
@Component
public class AuthDataInitializer implements CommandLineRunner {

    private final SysMenuRepository menuRepo;
    private final SysRoleRepository roleRepo;
    private final SysUserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    public AuthDataInitializer(SysMenuRepository menuRepo, SysRoleRepository roleRepo,
                               SysUserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.menuRepo = menuRepo;
        this.roleRepo = roleRepo;
        this.userRepo = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepo.existsByUsername("admin")) return;

        // 1. 权限点（C 菜单级 / F 按钮级）
        SysMenu productList = menu("物品查看", "product:list", "C", 1);
        SysMenu productAdd = menu("物品新增", "product:add", "F", 2);
        SysMenu productEdit = menu("物品编辑", "product:edit", "F", 3);
        SysMenu productDelete = menu("物品删除", "product:delete", "F", 4);
        SysMenu productPrice = menu("价格记录", "product:price", "F", 5);
        SysMenu systemUser = menu("用户管理", "system:user", "C", 6);
        SysMenu systemRole = menu("角色管理", "system:role", "C", 7);

        // 2. 角色
        SysRole adminRole = new SysRole();
        adminRole.setRoleName("超级管理员");
        adminRole.setRoleKey("admin");
        adminRole.setRemark("拥有全部权限");
        adminRole.setMenus(Set.of(productList, productAdd, productEdit, productDelete,
                productPrice, systemUser, systemRole));
        adminRole = roleRepo.save(adminRole);

        SysRole userRole = new SysRole();
        userRole.setRoleName("普通用户");
        userRole.setRoleKey("user");
        userRole.setRemark("只读查看商品");
        userRole.setMenus(Set.of(productList));
        roleRepo.save(userRole);

        // 3. 管理员账号
        SysUser admin = new SysUser();
        admin.setUsername("admin");
        admin.setNickname("管理员");
        admin.setPassword(passwordEncoder.encode("admin123"));
        admin.setStatus(1);
        admin.setRoles(Set.of(adminRole));
        userRepo.save(admin);
    }

    private SysMenu menu(String name, String perms, String type, int sort) {
        SysMenu m = new SysMenu();
        m.setMenuName(name);
        m.setPerms(perms);
        m.setMenuType(type);
        m.setSort(sort);
        return menuRepo.save(m);
    }
}
