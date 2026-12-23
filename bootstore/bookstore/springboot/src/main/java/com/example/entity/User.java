package com.example.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

@EqualsAndHashCode(callSuper = true)
@Data
public class User extends Account {

    /** 主键ID */
    private Integer id;
    /** 账号 */
    private String username;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String name;
    private String avatar;
    private String role;
    private String phone;
    private String email;
    private BigDecimal account;

}
