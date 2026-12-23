package com.example.mapper;

import com.example.entity.Orders;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface OrdersMapper {
    @Select("select * from `orders` where id = #{id} for update")
    Orders lockById(Integer id);


    int insert(Orders orders);

    void updateById(Orders orders);

    void deleteById(Integer id);

    @Select("select * from `orders` where id = #{id}")
    Orders selectById(Integer id);

    List<Orders> selectAll(Orders orders);

    @Select("select * from `orders` where time like concat(#{dateStr}, '%') and status = '已完成'")
    List<Orders> selectByDate(String dateStr);

}
