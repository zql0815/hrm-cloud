package com.hrm.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//dto
@Schema(description = "异步响应结果")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResponseResult<T> {
    @Schema(description = "响应状态码")
    private String code;
    @Schema(description = "错误描述")
    private String message;
    @Schema(description = "响应数据")
    private T data;

    public static <T> ResponseResult success(T data){
        ResponseResult result = new ResponseResult();
        result.code = "200";
        result.data = data;
        result.message = "操作成功!!";
        return result;
    }

    public static <T> ResponseResult failure(String code, String message){
        ResponseResult result = new ResponseResult();
        result.code = code;
        result.message = message;
        return result;
    }

    public static <T> ResponseResult failure(String message){
        return failure("500", message);
    }
}
