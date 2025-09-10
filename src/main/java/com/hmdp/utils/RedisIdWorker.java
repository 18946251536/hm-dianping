package com.hmdp.utils;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import javax.sql.DataSource;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

//全局ID  保持唯一，但是不易观察出规律
@Component
public class RedisIdWorker {
    /**
    * 开始时间戳
    */
    private static final long BEGIN_TIMESTAMP=1735693261L;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

//    序列号位数
    private static final int COUNT_BITS=32;
    @Autowired
    private DataSource dataSource;


    public long nextId(String keyPrefix){
//        1、生成时间戳
        LocalDateTime now = LocalDateTime.now();
//        转换成秒钟
        long nowSecond = now.toEpochSecond(ZoneOffset.UTC);
        long timestamp =nowSecond-BEGIN_TIMESTAMP;
//        System.out.println(timestamp);
//        2、生成序列号, redis自增,有上线，2^32；每一天一个key，添加日期
//        获取当前日期，精确到天
        String date = now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd"));
//        自增长
        Long count = stringRedisTemplate.opsForValue().increment("icr:" + keyPrefix + ":" + date);

//        3、拼接并返回
//        timestamp左移，并与count进行或运算（1个为真，就为真）
        return timestamp<<COUNT_BITS | count;
    }

}
