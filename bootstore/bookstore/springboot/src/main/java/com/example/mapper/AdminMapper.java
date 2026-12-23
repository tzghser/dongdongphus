package com.example.mapper;

import com.example.entity.Admin;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AdminMapper {
    @org.apache.ibatis.annotations.Update("update `admin` set password=#{next} where id=#{id} and password=#{previous}")
    int migratePassword(@org.apache.ibatis.annotations.Param("id") Integer id,@org.apache.ibatis.annotations.Param("previous") String previous,@org.apache.ibatis.annotations.Param("next") String next);


    int insert(Admin admin);

    void updateById(Admin admin);

    void deleteById(Integer id);

    @Select("select * from `admin` where id = #{id}")
    Admin selectById(Integer id);

    @Select("select * from `admin` where username = #{username}")
    Admin selectByUsername(String username);

    List<Admin> selectAll(Admin admin);

}
