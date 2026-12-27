package com.campus.stock.mapper;

import com.campus.stock.entity.Stock;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface WatchlistMapper {

    List<Stock> listByUser(@Param("userId") Long userId);

    int add(@Param("userId") Long userId, @Param("code") String code);

    int remove(@Param("userId") Long userId, @Param("code") String code);
}
