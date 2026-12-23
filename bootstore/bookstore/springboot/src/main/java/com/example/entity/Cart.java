package com.example.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Cart {

    /**ID */
    private Integer id;
    /**商品ID */
    private Integer goodsId;
    /**数量 */
    private Integer num;
    /**用户ID */
    private Integer userId;

    private String goodsImg;
    private String goodsName;
    private BigDecimal goodsPrice;
    private BigDecimal goodsDiscount;





}
