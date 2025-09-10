package com.hmdp.utils;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.hmdp.entity.Shop;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import static com.hmdp.utils.RedisConstants.*;

@Slf4j
@Component
public class CacheClient {
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    //    将任意对象序列化为json并存储在String类型的key中，并且可以设置TTL过期时间
    public void set(String key, Object value, Long time, TimeUnit unit) {
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value), time, unit);
    }

    //    将任意对象序列化为json并存储在String类型的key中，并且可以设置逻辑过期时间，用于处理缓存击穿
    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit unit) {
//        设置逻辑过期
        RedisData redisData = new RedisData();
        redisData.setData(value);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(time));
//        写入redis
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(redisData));
    }

    //    根据指定的key查询缓存，并序列化为指定类型，利用缓存控制的方式解决缓存穿透问题
    public <R,ID> R queryWithPassThrough(String keyPrefix, ID id, Class<R> type , Function<ID,R> dbFallback,Long time, TimeUnit unit) {
        String key = keyPrefix + id;
//        从redis中查询商户缓存
        String json = stringRedisTemplate.opsForValue().get(key);
//        判断是否存在
        if (StrUtil.isNotBlank(json)) {
//        存在直接返回
//            将json转成bean类型shop
            return JSONUtil.toBean(json,type);
        }
//        判断命中是否是空值
        if (json != null) {
            return null;
        }
//        不存在，根据id查询数据库
        R r=dbFallback.apply(id);
//        判断数据库中是否存在
        if (r == null) {
//            将空值写入redis
            stringRedisTemplate.opsForValue().set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
            //        不存在，返回错误
            return null;
        }
//        存在，写入redis
//        将bean转成json类型存入redis
        this.set(key, r, time, unit);
//        返回
        return r;
    }
//    根据指定的key查询缓存，并序列化为指定类型，需要利用逻辑过期解决缓存击穿问题

    //    创建线程池
    private static  final ExecutorService CACHE_REBUIlD_EXECUTOR= Executors.newFixedThreadPool(10);

    //    逻辑过期解决缓存击穿
    public  <R,ID> R queryWithLogicalExpire(String keyPrefix,ID id,Class<R> type,Function<ID,R> dbFallback,Long time, TimeUnit unit) {
        String key = keyPrefix + id;
//        1、从redis中查询商户缓存
        String json = stringRedisTemplate.opsForValue().get(key);
//        2、判断是否存在
        if (StrUtil.isBlank(json)) {
//        3、 不存在直接返回
//            将json转成bean类型shop
            return null;
        }
//        4、存在，需要把json反序列化为对象
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
//        data 为object类型，先转成JSONObject,再转成对应的对象
        JSONObject data = (JSONObject) redisData.getData();
        R r = JSONUtil.toBean(data, type);
        LocalDateTime expireTime = redisData.getExpireTime();
//        5、判断是否过期  当前时间在逻辑时间之后
        if (expireTime.isAfter(LocalDateTime.now())) {
//        6、未过期，返回shop信息
            return r;
        }
//        7、已过期，需要缓存重建
//        7、1、获取互斥锁
        String lockKey= keyPrefix+id;
        boolean isLock = tryLock(lockKey);
//        7、2、判断是否获取所成功
        if (isLock) {
//        7、3、成功，创建独立线程，实现缓存重建
            CACHE_REBUIlD_EXECUTOR.submit(()->{
                try {
//                重建缓存
//                    查询数据库
                    R r1 = dbFallback.apply(id);
//                    写入缓存
                    this.setWithLogicalExpire(lockKey, r1, time, unit);

                } catch (Exception e) {
                    e.printStackTrace();
                }finally {
//                释放锁
                    unLock(lockKey);
                }

            });
        }
//        7、4、返回过期的商铺信息
        return r;
    }

    //    上锁
    private boolean tryLock(String key){
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
//        避免Boolean拆装   直接返回true、false值
        return BooleanUtil.isTrue(flag);
    }

    //    释放锁
    private void unLock(String key){
        stringRedisTemplate.delete(key);
    }


}
