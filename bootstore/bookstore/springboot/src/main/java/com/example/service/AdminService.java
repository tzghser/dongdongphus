package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.Constants;
import com.example.common.enums.ResultCodeEnum;
import com.example.common.enums.RoleEnum;
import com.example.entity.Account;
import com.example.entity.Admin;
import com.example.exception.CustomException;
import com.example.mapper.AdminMapper;
import com.example.utils.TokenUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.List;
import com.example.utils.Checks;
import com.example.utils.Passwords;

/**
 * 业务层方法
 */
@Service
public class AdminService {

    @Resource
    private AdminMapper adminMapper;

    public void add(Admin admin) {
        Checks.text(admin.getUsername(),50,"账号");
        Checks.contact(admin.getPhone(),admin.getEmail());
        Admin dbAdmin = adminMapper.selectByUsername(admin.getUsername());
        if (ObjectUtil.isNotNull(dbAdmin)) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }
        if (ObjectUtil.isEmpty(admin.getPassword())) {
            admin.setPassword(Constants.USER_DEFAULT_PASSWORD);
        }
        if (ObjectUtil.isEmpty(admin.getName())) {
            admin.setName(admin.getUsername());
        }
        admin.setPassword(Passwords.hash(admin.getPassword()));
        admin.setRole(RoleEnum.ADMIN.name());
        adminMapper.insert(admin);
    }

    public void updateById(Admin admin) {
        Checks.owner(admin.getId());
        Checks.text(admin.getName(),50,"姓名");
        Checks.contact(admin.getPhone(),admin.getEmail());
        Admin safe=new Admin(); safe.setId(admin.getId());safe.setName(admin.getName());safe.setPhone(admin.getPhone());safe.setEmail(admin.getEmail());safe.setAvatar(admin.getAvatar());
        adminMapper.updateById(safe);
    }

    public void deleteById(Integer id) {
        Checks.adminOnly();
        adminMapper.deleteById(id);
    }

    public void deleteBatch(List<Integer> ids) {
        Checks.adminOnly();
        for (Integer id : ids) {
            adminMapper.deleteById(id);
        }
    }

    public Admin selectById(Integer id) {
        return adminMapper.selectById(id);
    }

    public List<Admin> selectAll(Admin admin) {
        return adminMapper.selectAll(admin);
    }

    public PageInfo<Admin> selectPage(Admin admin, Integer pageNum, Integer pageSize) {
        com.example.utils.Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
        PageHelper.startPage(pageNum, pageSize);
        List<Admin> list = adminMapper.selectAll(admin);
        return PageInfo.of(list);
    }

    /**
     * 登录
     */
    public Admin login(Account account) {
        Admin dbAdmin = adminMapper.selectByUsername(account.getUsername());
        if (ObjectUtil.isNull(dbAdmin)) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }
        if (!Passwords.matches(account.getPassword(),dbAdmin.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }
        if (!Passwords.encoded(dbAdmin.getPassword())) {
            String next=Passwords.hashLegacy(account.getPassword());
            if(adminMapper.migratePassword(dbAdmin.getId(),dbAdmin.getPassword(),next)==0) {
                dbAdmin=adminMapper.selectById(dbAdmin.getId());
                Checks.require(Passwords.matches(account.getPassword(),dbAdmin.getPassword()),"密码已变更，请重新登录");
            } else dbAdmin.setPassword(next);
        }
        // 生成token
        String token = TokenUtils.createToken(dbAdmin.getId() + "-" + dbAdmin.getRole(), dbAdmin.getPassword());
        dbAdmin.setToken(token);
        return dbAdmin;
    }

    /**
     * 修改密码
     */
    public void updatePassword(Account account) {
        Account current=Checks.current();
        Checks.require("ADMIN".equals(current.getRole()),"角色不匹配");
        Admin dbAdmin=adminMapper.selectById(current.getId());
        Checks.require(Passwords.matches(account.getPassword(),dbAdmin.getPassword()),"原密码错误");
        dbAdmin.setPassword(Passwords.hash(account.getNewPassword()));
        adminMapper.updateById(dbAdmin);
    }
}
