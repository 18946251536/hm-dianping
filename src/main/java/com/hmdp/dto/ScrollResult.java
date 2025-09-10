package com.hmdp.dto;

import lombok.Data;

import java.util.List;
//  滚动分页的结果
@Data
public class ScrollResult {
//    查询的结果的集合
    private List<?> list;
//    上一次查询的数据的最小的时间戳
    private Long minTime;
//    偏移量，查询的数量
    private Integer offset;
}
