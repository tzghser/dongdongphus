package com.example.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderDetail {

    /**ID */
    private Integer id;
    /**商品名称 */
    private String goodsName;
    /**商品图片 */
    private String goodsImg;
    /**商品ID */
    private Integer goodsId;
    /**购买数量 */
    private Integer num;
    /**单价 */
    private BigDecimal price;
    /**折扣 */
    private BigDecimal discount;
    /**订单ID */
    private Integer orderId;

}
