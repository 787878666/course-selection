package com.example.selectcourse.common;

/**
 * 业务异常，携带可展示给用户的信息。
 */
public class BizException extends RuntimeException {

    public BizException(String message) {
        super(message);
    }
}
