package com.goods.entity;

import jakarta.persistence.*;

/** 菜单 / 权限点 */
@Entity
@Table(name = "sys_menu")
public class SysMenu {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String menuName;

    /** 权限码，如 product:add */
    @Column(nullable = false, unique = true, length = 100)
    private String perms;

    /** M 目录 / C 菜单 / F 按钮 */
    @Column(nullable = false, length = 1)
    private String menuType = "F";

    private Long parentId;

    @Column(nullable = false)
    private Integer sort = 0;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMenuName() { return menuName; }
    public void setMenuName(String menuName) { this.menuName = menuName; }
    public String getPerms() { return perms; }
    public void setPerms(String perms) { this.perms = perms; }
    public String getMenuType() { return menuType; }
    public void setMenuType(String menuType) { this.menuType = menuType; }
    public Long getParentId() { return parentId; }
    public void setParentId(Long parentId) { this.parentId = parentId; }
    public Integer getSort() { return sort; }
    public void setSort(Integer sort) { this.sort = sort; }
}
