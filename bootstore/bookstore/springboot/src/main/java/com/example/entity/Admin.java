package com.example.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;

@EqualsAndHashCode(callSuper = true)
@Data
public class Admin extends Account {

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

}
