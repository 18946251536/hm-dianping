-- 比较线程标示与锁中的标示是否一致   KEYS[1]是锁的key ,AVG[1]是当前线程标示
if (redis.call('get', KEYS[1]) == AVG[1]) then
    --    释放锁
    return redis.call('del', KEYS[1])
end
return 0