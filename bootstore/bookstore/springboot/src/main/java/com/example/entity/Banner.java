package com.example.entity;

import lombok.Data;

@Data
public class Banner {

    /**ID */
    private Integer id;
    private String img;
    /**商品ID */
    private Integer goodsId;
    private String goodsName;

}
