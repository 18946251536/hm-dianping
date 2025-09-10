package com.hmdp.utils;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import javax.annotation.Resource;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class SimpleRedisLock implements ILock{

    private String name;
    private StringRedisTemplate stringRedisTemplate;

    public SimpleRedisLock(String name, StringRedisTemplate stringRedisTemplate) {
        this.name = name;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    private static final String KEY_PREFIX = "lock:";
    private static final String ID_PREFIX = UUID.randomUUID().toString()+"-";
//    提前加载脚本
    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;
    static {
        UNLOCK_SCRIPT = new DefaultRedisScript<>();//初始化
        UNLOCK_SCRIPT.setLocation(new ClassPathResource("unlock.lua"));//设置脚本的位置
        UNLOCK_SCRIPT.setResultType(Long.class);//设置返回值
    }

    @Override
    public boolean tryLock(long timeout) {
//        获取线程标示
        String threadId =ID_PREFIX+ Thread.currentThread().getId();
//        获取锁
        Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(KEY_PREFIX + name, threadId, timeout, TimeUnit.SECONDS);
//      Boolean 会自动拆箱，拆箱若返回空指针，会报错
        return Boolean.TRUE.equals(success);
    }
    @Override
    public void unlock() {
//        调用lua脚本
        stringRedisTemplate.execute(
                UNLOCK_SCRIPT,
                Collections.singletonList(KEY_PREFIX + name),//将KEY_PREFIX + name放在集合中
                ID_PREFIX+ Thread.currentThread().getId()//线程标示
                );
    }

//    @Override
//    public void unlock() {
////        获取线程标示
//        String threadId =ID_PREFIX+ Thread.currentThread().getId();
////        获取锁中的标示
//        String id = stringRedisTemplate.opsForValue().get(KEY_PREFIX + name);
////        判断锁是否一致
//        if(threadId.equals(id)){
//            //        释放锁
//            stringRedisTemplate.delete(KEY_PREFIX + name);
//        }
//
//    }
}
