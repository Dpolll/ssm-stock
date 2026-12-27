package com.campus.stock.mapper;

import com.campus.stock.entity.Quote;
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

    /** 最新交易日的全部行情快照（沪深 300 只，含名称）——首页统计、涨跌幅榜用。 */
    List<Quote> selectLatestQuotes();

    /** 最近 days 个自然日内的全部日线（只有 code / trade_date / close / volume）——选股筛选用。 */
    List<StockDaily> selectForScreen(@Param("days") int days);
}
