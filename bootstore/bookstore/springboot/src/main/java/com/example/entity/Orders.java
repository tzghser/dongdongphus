package com.example.entity;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class Orders {

    /**ID */
    private Integer id;
    /**订单名称 */
    private String name;
    /**订单编号 */
    private String orderNo;
    /**总价格 */
    private BigDecimal total;
    /**交易时间 */
    private String time;
    /**购买人ID */
    private Integer userId;
    /**状态 */
    private String status;
    /**收货地址 */
    private Integer addressId;
    private String userName;
    private String addressName;
    private String addressPhone;
    private String address;

    /**数组存放订单详情 */
    private List<OrderDetail> orderDetailList;

}
