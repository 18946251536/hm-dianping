package com.hmdp;

import com.hmdp.entity.Shop;
import com.hmdp.service.impl.ShopServiceImpl;
import com.hmdp.utils.RedisIdWorker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.SHOP_GEO_KEY;

@SpringBootTest
class HmDianPingApplicationTests {
    @Resource
    private ShopServiceImpl shopService;

    @Resource
    private RedisIdWorker redisIdWorker;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

   /* @Test
    void testSaveShop(){
        shopService.saveShop2Redis(1L,10L);
    }*/

    @Test
    void testIdWork(){
        for (int i = 0; i < 50; i++) {
            long id = redisIdWorker.nextId("shop");
            System.out.println(id);

        }
    }
    @Test
    void loadShopData(){
//        查询店铺信息
        List<Shop> list = shopService.list();
//        把店铺分组。按照typeId分组，id一致的放到一个集合
        Map<Long,List<Shop>> map=list.stream().collect(Collectors.groupingBy(Shop::getTypeId));
//        分批完成存储
        for (Map.Entry<Long, List<Shop>> entry : map.entrySet()) {
//            获取类型
            Long typeId = entry.getKey();
            String key=SHOP_GEO_KEY+typeId;
//            获取同类型的店铺的集合
            List<Shop> value = entry.getValue();
            ArrayList<RedisGeoCommands.GeoLocation<String>> locations = new ArrayList<>(value.size());
//            写入redis
            for (Shop shop : value) {
//                  每一个店铺都要发一次请求
//                stringRedisTemplate.opsForGeo().add(key,new Point(shop.getX(),shop.getY()),shop.getId().toString());
                locations.add(new RedisGeoCommands.GeoLocation<>(
                        shop.getId().toString(),//member
                        new Point(shop.getX(), shop.getY())//位置
                ));
            }
            stringRedisTemplate.opsForGeo().add(key,locations);//以location集合的方式发送请求
        }
    }

    @Test
    void testHyperLogLog(){
        String[] values=new String[1000];
        int j=0;
        for(int i=0;i<1000000;i++){
            j=i%1000;
            values[j]="user_"+i;
            if (j==999){
//                发送到redis
                stringRedisTemplate.opsForHyperLogLog().add("hl2",values);
            }
        }
//        统计数量
        Long count = stringRedisTemplate.opsForHyperLogLog().size("hl2");
        System.out.println(count);
    }
}
