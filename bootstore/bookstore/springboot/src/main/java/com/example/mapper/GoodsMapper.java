package com.example.mapper;

import com.example.entity.Goods;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface GoodsMapper {
    @org.apache.ibatis.annotations.Update("update goods set store=store+#{num} where id=#{id}")
    int restore(@org.apache.ibatis.annotations.Param("id") Integer id,@org.apache.ibatis.annotations.Param("num") Integer num);
    @org.apache.ibatis.annotations.Update("update goods set sale_count=sale_count+#{num} where id=#{id}")
    int sold(@org.apache.ibatis.annotations.Param("id") Integer id,@org.apache.ibatis.annotations.Param("num") Integer num);
    @org.apache.ibatis.annotations.Update("update goods set store=store-#{num} where id=#{id} and store>=#{num} and status='上架'")
    int reserve(@org.apache.ibatis.annotations.Param("id") Integer id,@org.apache.ibatis.annotations.Param("num") Integer num);

    @Select("select * from `goods` where id = #{id} for update")
    Goods lockById(Integer id);


    int insert(Goods goods);

    void updateById(Goods goods);

    void deleteById(Integer id);

    @Select("select * from `goods` where id = #{id}")
    Goods selectById(Integer id);

    List<Goods> selectAll(Goods goods);

}
