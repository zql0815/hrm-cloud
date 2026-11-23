package com.hrm.backend.utils;

import com.hrm.backend.exception.BusinessException;
import com.hrm.backend.exception.ErrorCodeEnum;

public class AssertUtil {
    public static void throwTf(Boolean condition,
                               ErrorCodeEnum errorCodeEnum){
        if (condition){
            throw new BusinessException(errorCodeEnum);
        }
    }
}
