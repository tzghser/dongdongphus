package com.example.service;

import cn.hutool.core.util.ObjectUtil;
import com.example.common.Constants;
import com.example.common.enums.ResultCodeEnum;
import com.example.common.enums.RoleEnum;
import com.example.entity.Account;
import com.example.entity.Admin;
import com.example.entity.User;
import com.example.exception.CustomException;
import com.example.mapper.UserMapper;
import com.example.utils.TokenUtils;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import com.example.utils.Checks;
import com.example.utils.Passwords;

/**
 * 业务层方法
 */
@Service
public class UserService {

    @Resource
    private UserMapper userMapper;

    public void add(User user) {
        Checks.text(user.getUsername(),50,"账号");
        Checks.contact(user.getPhone(),user.getEmail());
        User dbUser = userMapper.selectByUsername(user.getUsername());
        if (ObjectUtil.isNotNull(dbUser)) {
            throw new CustomException(ResultCodeEnum.USER_EXIST_ERROR);
        }
        if (ObjectUtil.isEmpty(user.getPassword())) {
            user.setPassword(Constants.USER_DEFAULT_PASSWORD);
        }
        if (ObjectUtil.isEmpty(user.getName())) {
            user.setName(user.getUsername());
        }
        user.setPassword(Passwords.hash(user.getPassword()));
        user.setRole(RoleEnum.USER.name());
        user.setAccount(BigDecimal.ZERO);
        user.setId(null);
        userMapper.insert(user);
    }

    public void updateById(User user) {
        Checks.owner(user.getId());
        Checks.text(user.getName(),50,"姓名");
        Checks.contact(user.getPhone(),user.getEmail());
        User safe=new User(); safe.setId(user.getId());safe.setName(user.getName());safe.setPhone(user.getPhone());safe.setEmail(user.getEmail());safe.setAvatar(user.getAvatar());
        userMapper.updateById(safe);
    }

    public void deleteById(Integer id) {
        Checks.adminOnly();
        userMapper.deleteById(id);
    }

    public void deleteBatch(List<Integer> ids) {
        Checks.adminOnly();
        for (Integer id : ids) {
            userMapper.deleteById(id);
        }
    }

    public User selectById(Integer id) {
        return userMapper.selectById(id);
    }

    public List<User> selectAll(User user) {
        return userMapper.selectAll(user);
    }

    public PageInfo<User> selectPage(User user, Integer pageNum, Integer pageSize) {
        com.example.utils.Checks.require(pageNum!=null&&pageNum>0&&pageSize!=null&&pageSize>0&&pageSize<=100,"分页参数无效");
        PageHelper.startPage(pageNum, pageSize);
        List<User> list = userMapper.selectAll(user);
        return PageInfo.of(list);
    }

    /**
     * 登录
     */
    public User login(Account account) {
        User dbUser = userMapper.selectByUsername(account.getUsername());
        if (ObjectUtil.isNull(dbUser)) {
            throw new CustomException(ResultCodeEnum.USER_NOT_EXIST_ERROR);
        }
        if (!Passwords.matches(account.getPassword(),dbUser.getPassword())) {
            throw new CustomException(ResultCodeEnum.USER_ACCOUNT_ERROR);
        }
        if (!Passwords.encoded(dbUser.getPassword())) {
            String next=Passwords.hashLegacy(account.getPassword());
            if(userMapper.migratePassword(dbUser.getId(),dbUser.getPassword(),next)==0) {
                dbUser=userMapper.selectById(dbUser.getId());
                Checks.require(Passwords.matches(account.getPassword(),dbUser.getPassword()),"密码已变更，请重新登录");
            } else dbUser.setPassword(next);
        }
        // 生成token
        String token = TokenUtils.createToken(dbUser.getId() + "-" + dbUser.getRole(), dbUser.getPassword());
        dbUser.setToken(token);
        return dbUser;
    }

    public void updateAccount(BigDecimal account) {
        Checks.require(account!=null&&account.signum()>0&&account.compareTo(new BigDecimal("10000"))<=0&&account.scale()<=2,"模拟充值金额须大于0且不超过10000元，最多两位小数");
        Account currentUser = Checks.current();
        userMapper.updateAccount(currentUser.getId(), account);
    }

    /**
     * 修改密码
     */
    public void updatePassword(Account account) {
        Account current=Checks.current();
        Checks.require("USER".equals(current.getRole()),"角色不匹配");
        User dbUser=userMapper.selectById(current.getId());
        Checks.require(Passwords.matches(account.getPassword(),dbUser.getPassword()),"原密码错误");
        dbUser.setPassword(Passwords.hash(account.getNewPassword()));
        userMapper.updateById(dbUser);
    }
}
