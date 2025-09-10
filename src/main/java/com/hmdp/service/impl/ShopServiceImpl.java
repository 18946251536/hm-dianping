package com.hmdp.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.hmdp.dto.Result;
import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.utils.CacheClient;
import com.hmdp.utils.RedisConstants;
import com.hmdp.utils.RedisData;
import com.hmdp.utils.SystemConstants;
import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.*;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CacheClient cacheClient;

    @Override
    public Result queryById(Long id) {
//        缓存穿透
//        Shop shop = queryWithPassThrough(id);
//        Shop shop1 = cacheClient.queryWithPassThrough(CACHE_SHOP_KEY, id, Shop.class, this::getById, CACHE_SHOP_TTL, TimeUnit.MINUTES);
//        互斥锁解决缓存击穿
//        Shop shop=queryWithMutex(id);
//        逻辑过期解决互斥锁
//        Shop shop = queryWithLogicalExpire(id);
        Shop shop = cacheClient.queryWithLogicalExpire(CACHE_SHOP_KEY, id, Shop.class, this::getById, CACHE_SHOP_TTL, TimeUnit.MINUTES);
//        返回
        if(shop==null){
            return Result.fail("店铺不存在！");
        }
        return Result.ok(shop);
    }

/*//    创建线程池
    private static  final ExecutorService CACHE_REBUIlD_EXECUTOR= Executors.newFixedThreadPool(10);

    //    逻辑过期解决缓存击穿
    private Shop queryWithLogicalExpire(Long id) {
        String key = CACHE_SHOP_KEY + id;
//        1、从redis中查询商户缓存
        String shopJson = stringRedisTemplate.opsForValue().get(key);
//        2、判断是否存在
        if (StrUtil.isBlank(shopJson)) {
//        3、 不存在直接返回
//            将json转成bean类型shop
            return null;
        }
//        4、存在，需要把json反序列化为对象
        RedisData redisData = JSONUtil.toBean(shopJson, RedisData.class);
//        data 为object类型，先转成JSONObject,再转成对应的对象
        JSONObject data = (JSONObject) redisData.getData();
        Shop shop = JSONUtil.toBean(data, Shop.class);
        LocalDateTime expireTime = redisData.getExpireTime();
//        5、判断是否过期  当前时间在逻辑时间之后
        if (expireTime.isAfter(LocalDateTime.now())) {
//        6、未过期，返回shop信息
            return shop;
        }
//        7、已过期，需要缓存重建
//        7、1、获取互斥锁
        String lockKey= LOCK_SHOP_KEY+id;
        boolean isLock = tryLock(lockKey);
//        7、2、判断是否获取所成功
        if (isLock) {
//        7、3、成功，创建独立线程，实现缓存重建
            CACHE_REBUIlD_EXECUTOR.submit(()->{
                try {
//                重建缓存
                    this.saveShop2Redis(id,20L);
                } catch (Exception e) {
                    e.printStackTrace();
                }finally {
//                释放锁
                    unLock(lockKey);
                }

            });
        }
//        7、4、返回过期的商铺信息
        return shop;
    }*/
/*
//    互斥锁解决缓存击穿
    private Shop queryWithMutex(Long id) {
        String key = CACHE_SHOP_KEY + id;
//        1、从redis中查询商户缓存
        String shopJson = stringRedisTemplate.opsForValue().get(key);
//        2、判断是否存在
        if (StrUtil.isNotBlank(shopJson)) {
//        3、存在直接返回
//            将json转成bean类型shop
            return JSONUtil.toBean(shopJson, Shop.class);
        }
//        判断命中是否是空值
        if (shopJson!=null){
            return null;
        }
//        4、不存在，实现缓存重建
//        获取互斥锁
        Shop shop = null;
        try {
            boolean isLock = tryLock(LOCK_SHOP_KEY);
//        判断是否获取成功
            if (!isLock){
    //        失败，休眠、重试

                    Thread.sleep(LOCK_SHOP_TTL);
                    return queryWithMutex(id);

            }
//        成功，根据id查询数据库
            shop = getById(id);
//        5、判断数据库中是否存在
            if (shop == null) {
    //            将空值写入redis
                stringRedisTemplate.opsForValue().set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
                //        不存在，返回错误
                return null;
            }
//       6、 存在，写入redis
//        将bean转成json类型存入redis
            stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop),CACHE_SHOP_TTL, TimeUnit.MINUTES);
        } catch (InterruptedException e) {
            e.printStackTrace();
        }finally {
            //        7、释放互斥锁
            unLock(key);
        }

//        8、返回
        return shop;
    }*/

//    缓存穿透
//    public Shop queryWithPassThrough(Long id) {
//        String key = CACHE_SHOP_KEY + id;
////        从redis中查询商户缓存
//        String shopJson = stringRedisTemplate.opsForValue().get(key);
////        判断是否存在
//        if (StrUtil.isNotBlank(shopJson)) {
////        存在直接返回
////            将json转成bean类型shop
//            return JSONUtil.toBean(shopJson, Shop.class);
//        }
////        判断命中是否是空值
//        if (shopJson!=null){
//            return null;
//        }
////        不存在，根据id查询数据库
//        Shop shop = getById(id);
////        判断数据库中是否存在
//        if (shop == null) {
////            将空值写入redis
//            stringRedisTemplate.opsForValue().set(key, "", CACHE_NULL_TTL, TimeUnit.MINUTES);
//            //        不存在，返回错误
//            return null;
//        }
////        存在，写入redis
////        将bean转成json类型存入redis
//        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shop),CACHE_SHOP_TTL, TimeUnit.MINUTES);
////        返回
//        return shop;
//    }

////    上锁
//    private boolean tryLock(String key){
//        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", 10, TimeUnit.SECONDS);
////        避免Boolean拆装   直接返回true、false值
//        return BooleanUtil.isTrue(flag);
//    }
//
////    释放锁
//    private void unLock(String key){
//        stringRedisTemplate.delete(key);
//    }

//    public void saveShop2Redis(Long id, Long expiresSecond){
////        1、查询店铺数据
//        Shop shop = getById(id);
////        2、封存逻辑过期时间
//        RedisData redisData = new RedisData();
//        redisData.setData(shop);
////        在当前基础上加多少分钟
//        redisData.setExpireTime(LocalDateTime.now().plusSeconds(expiresSecond));
//                //        3、写入Redis
//        stringRedisTemplate.opsForValue().set(CACHE_SHOP_KEY+id,JSONUtil.toJsonStr(redisData));
//    }

    @Override
    public Result update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("店铺id不能为空");
        }
//        更新数据库
        updateById(shop);
//        删除缓存
        stringRedisTemplate.delete(CACHE_SHOP_KEY+id);
        return Result.ok();
    }

    @Override
    public Result queryShopByType(Integer typeId, Integer current, Double x, Double y) {
//        判断是否需要根据坐标查询
        if(x==null||y==null){
            // 根据类型分页查询
            Page<Shop> page = query()
                    .eq("type_id", typeId)
                    .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
            // 返回数据
            return Result.ok(page.getRecords());
        }
//        计算分页参数
        int from=(current-1)*SystemConstants.DEFAULT_PAGE_SIZE;//开始
        int end=current*SystemConstants.DEFAULT_PAGE_SIZE;//结束
//        查询redis，按照距离排序、分页。shopId、distance
        String key=SHOP_GEO_KEY+typeId;
        GeoResults<RedisGeoCommands.GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                .search(
                        key,
                        GeoReference.fromCoordinate(x, y),//一个给的经纬度作为圆心
                        new Distance(5000),//距离5000米
                        RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance()
                                .limit(end)//只能从0开始到end的数据
                );
//        解析出id
        if (results==null){
            return Result.ok(Collections.emptyList());
        }
        List<GeoResult<RedisGeoCommands.GeoLocation<String>>> list = results.getContent();
        if (list.size()<=from){
//            没有下一页，结束
            return Result.ok(Collections.emptyList());
        }
//        截取从from到end  skip（from）跳过from之前的数据，不需要copy
        List<Long> ids=new ArrayList<>(list.size());//将解析出来的id转成Long类型传入
        Map<String,Distance> distanceMap=new HashMap<>(list.size());//将每个店铺的id与各自地址对应
        list.stream().skip(from).forEach(result -> {
//            获取店铺id
            String shopIdStr = result.getContent().getName();
            ids.add(Long.valueOf(shopIdStr));
//            获取距离
            Distance distance = result.getDistance();
            distanceMap.put(shopIdStr, distance);
        });
//        根据id查询店铺
        String idStr = StrUtil.join(",", ids);
        List<Shop> shops = query().in("id", ids).last("order by field (id," + idStr + ")").list();
        for (Shop shop : shops) {
            shop.setDistance(distanceMap.get(shop.getId().toString()).getValue());
        }
//        返回
        return Result.ok(shops);
    }
}
