package com.hmdp.utils;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RedisData {
//    逻辑过期时间
    private LocalDateTime expireTime;
//    存入其他数据，万能数据类型
    private Object data;
}
