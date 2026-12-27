package com.campus.stock.mapper;

import com.campus.stock.entity.SysUser;

public interface SysUserMapper {

    SysUser findByUsername(String username);

    int insert(SysUser user);
}
