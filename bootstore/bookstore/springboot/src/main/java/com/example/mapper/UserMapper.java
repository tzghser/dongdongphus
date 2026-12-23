package com.example.mapper;

import com.example.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;

public interface UserMapper {
    @Update("update `user` set password=#{next} where id=#{id} and password=#{previous}")
    int migratePassword(@org.apache.ibatis.annotations.Param("id") Integer id,@org.apache.ibatis.annotations.Param("previous") String previous,@org.apache.ibatis.annotations.Param("next") String next);

    @Select("select * from `user` where id = #{id} for update")
    User lockById(Integer id);


    int insert(User user);

    void updateById(User user);

    void deleteById(Integer id);

    @Select("select * from `user` where id = #{id}")
    User selectById(Integer id);

    @Select("select * from `user` where username = #{username}")
    User selectByUsername(String username);

    List<User> selectAll(User user);

    @Update("update `user` set account = account + #{account} where id = #{id}")
    void updateAccount(@Param("id") Integer id, @Param("account") BigDecimal account);

}
