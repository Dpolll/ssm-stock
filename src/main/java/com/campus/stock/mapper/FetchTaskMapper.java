package com.campus.stock.mapper;

import com.campus.stock.entity.FetchTask;
import org.apache.ibatis.annotations.Param;

import java.util.List;

public interface FetchTaskMapper {

    int insert(FetchTask task);

    int start(@Param("id") Long id, @Param("total") int total);

    int finish(@Param("id") Long id, @Param("ok") int ok, @Param("failed") int failed,
               @Param("status") String status, @Param("message") String message);

    FetchTask latest();

    List<FetchTask> list(@Param("limit") int limit);

    /** 启动清理：把所有 RUNNING 的僵尸任务置为 FAILED。 */
    int failStuck(@Param("message") String message);
}
