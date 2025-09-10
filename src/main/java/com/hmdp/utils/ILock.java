package com.hmdp.utils;

public interface ILock {

//    尝试获取锁
//    timeoutSec  锁持有的超时时间，过期自动释放
//    true 代表获取锁成功， false 代表获取锁失败
    boolean tryLock(long timeout);

//     释放锁
    void unlock();
}
