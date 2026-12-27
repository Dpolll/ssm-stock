package com.campus.stock.mapper;

import com.campus.stock.entity.StockDaily;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

public interface StockDailyMapper {

    /** 批量 upsert：一只股票一天一条，全量重抓时覆盖旧值（前复权会变，不能写增量）。 */
    int batchUpsert(@Param("list") List<StockDaily> list);

    /** 取某只股票最近 limit 根日线，按时间升序返回。 */
    List<StockDaily> selectByCode(@Param("code") String code, @Param("limit") int limit);

    int countAll();

    LocalDate selectMaxDate();
}
