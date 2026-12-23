package com.example.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Goods {

    /**ID */
    private Integer id;
    /**名称 */
    private String name;
    /**图书编号 */
    private String no;

    private String author;
    private String publisher;

    private String description;
    private String img;

    private BigDecimal price;
    private BigDecimal discount;

    private Integer store;

    /**分类ID */
    private Integer categoryId;
    /**上架状态 */
    private String status;
    /**销量 */
    private Integer saleCount;
    /**浏览量 */
    private Integer viewCount;
    /**日期 */
    private String date;
    private String categoryName;

    /**是否收藏 */
    private Boolean userCollect;


}
