package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.hmdp.dto.Result;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.data.redis.core.ReactiveSetOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

import java.util.List;
import java.util.stream.Collectors;

import static com.hmdp.utils.RedisConstants.CACHE_SHOPTYPE_KEY;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result getTypeList() {
        String key = CACHE_SHOPTYPE_KEY + "list";
////        从redis查询缓存
//        String list = stringRedisTemplate.opsForValue().get(key);
////        判读是否存在
//        if(StrUtil.isNotBlank(list)){
////            将string转成list类型
//            List<ShopType> shopTypeList = JSONUtil.toList(list, ShopType.class);
//            //        存在。返回
//            return Result.ok(shopTypeList);
//        }
////        不存在，从数据库查询列表
//        List<ShopType> shopTypeList = list();
////        判断数据库中是否存在
//        if (shopTypeList == null) {
////        不存在报错
//            return Result.fail("店铺类型列表为空");
//        }
////        存在，存入缓存
//        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(shopTypeList));//将list转成json
////        返回
//        return Result.ok(shopTypeList);
        List<String> listJson = stringRedisTemplate.opsForList().range(key, 0, -1);
        if (listJson == null || listJson.isEmpty()) {
            for (String s : listJson) {
                // 解析每个JSON对象为ShopType
                List<ShopType> shopTypeList = listJson.stream()
                        .map(json -> JSONUtil.toBean(json, ShopType.class))
                        .collect(Collectors.toList());
                return Result.ok(shopTypeList);
            }
        }
        List<ShopType> shopTypeList = list();
        if (shopTypeList == null || shopTypeList.isEmpty()) {
            return Result.fail("店铺类型列表为空");
        }

        for (ShopType shopType : shopTypeList) {
            stringRedisTemplate.opsForList().rightPush(key, JSONUtil.toJsonStr(shopType));
        }
        return Result.ok(shopTypeList);


    }
}
