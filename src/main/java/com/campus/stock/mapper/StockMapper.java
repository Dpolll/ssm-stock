package com.campus.stock.mapper;

import com.campus.stock.entity.Stock;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface StockMapper {

    List<Stock> listAll();

    List<Stock> search(@Param("keyword") String keyword,
                       @Param("offset") int offset,
                       @Param("size") int size);

    int count(@Param("keyword") String keyword);

    Stock findByCode(@Param("code") String code);

    int upsert(Stock stock);
}
