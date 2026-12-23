package com.example.entity;

import lombok.Data;

@Data
public class Comment {
    /**ID */
    private Integer id;
    /**评价内容 */
    private String content;
    /**用户ID */
    private Integer userId;
    /**商品ID */
    private Integer goodsId;

    private String time;
    private String userName;
    private String userAvatar;
    private String goodsName;
    private String goodsImg;


}
