package com.example.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Collect {

    /**ID */
    private Integer id;
    /**商品ID */
    private Integer goodsId;
    /**用户ID */
    private Integer userId;

    private String time;

    private String goodsName;
    private String goodsImg;
    private String userName;
    private BigDecimal goodsPrice;
    private BigDecimal goodsDiscount;

}
