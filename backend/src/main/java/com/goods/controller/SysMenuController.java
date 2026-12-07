package com.goods.controller;

import com.goods.entity.SysMenu;
import com.goods.repo.SysMenuRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sys/menus")
@PreAuthorize("hasAuthority('system:role')")
public class SysMenuController {

    private final SysMenuRepository menuRepo;

    public SysMenuController(SysMenuRepository menuRepo) {
        this.menuRepo = menuRepo;
    }

    /** 全部权限点（用于角色管理勾选） */
    @GetMapping
    public List<SysMenu> list() {
        return menuRepo.findAllByOrderBySortAsc();
    }
}
