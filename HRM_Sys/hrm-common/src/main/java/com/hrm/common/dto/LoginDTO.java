package com.hrm.common.dto;

import lombok.Data;

@Data
public class LoginDTO {
    private String username;
    private String password;
    private Boolean remember;
}