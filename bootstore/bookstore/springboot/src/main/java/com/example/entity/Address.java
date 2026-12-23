package com.example.entity;

import lombok.Data;

@Data
public class Address {

    /**ID */
    private Integer id;
    /**用户ID */
    private Integer userId;
    private String name;
    private String phone;
    private String address;

}
