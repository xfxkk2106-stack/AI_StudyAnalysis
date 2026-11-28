package com.studyanalysis.config;

import lombok.Data;

/**
 * 统一响应结果包装类
 *
 * @param <T> 数据类型
 */
@Data
public class Result<T> {

    /** 响应码 */
    private int code;

    /** 响应消息 */
    private String message;

    /** 响应数据 */
    private T data;

    public Result() {
    }

    public Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
    }

    /**
     * 判断是否成功
     *
     * @return 是否成功
     */
    public boolean isSuccess() {
        return this.code == 200;
    }
}
