package com.hrm.common.utils;

import com.hrm.common.exception.BusinessException;
import com.hrm.common.exception.ErrorCodeEnum;

public class AssertUtil {
    public static void throwTf(Boolean condition,
                               ErrorCodeEnum errorCodeEnum){
        if (condition){
            throw new BusinessException(errorCodeEnum);
        }
    }

    public static void throwTf(Boolean condition,
                               ErrorCodeEnum errorCodeEnum,
                               String message){
        if (condition){
            throw new BusinessException(errorCodeEnum, message);
        }
    }
}