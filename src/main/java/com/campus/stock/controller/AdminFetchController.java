package com.campus.stock.controller;

import com.campus.stock.common.Result;
import com.campus.stock.entity.FetchTask;
import com.campus.stock.mapper.FetchTaskMapper;
import com.campus.stock.service.MarketDataService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 管理员后台：立即抓取 / 看抓取任务状态（需要 ADMIN 角色，AuthInterceptor 拦）。 */
@RestController
@RequestMapping("/api/admin")
public class AdminFetchController {

    @Autowired
    private MarketDataService marketDataService;
    @Autowired
    private FetchTaskMapper fetchTaskMapper;

    @PostMapping("/fetch")
    public Result<Map<String, Object>> fetch() {
        boolean started = marketDataService.tryStartAsync();
        if (!started) {
            return Result.fail(409, "已有抓取任务在运行，请稍候");
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("started", true);
        return Result.ok(m);
    }

    @GetMapping("/fetch/latest")
    public Result<Map<String, Object>> latest() {
        return Result.ok(toMap(fetchTaskMapper.latest()));
    }

    @GetMapping("/fetch/list")
    public Result<List<Map<String, Object>>> list() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (FetchTask t : fetchTaskMapper.list(10)) {
            rows.add(toMap(t));
        }
        return Result.ok(rows);
    }

    private Map<String, Object> toMap(FetchTask t) {
        if (t == null) {
            return null;
        }
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("startedAt", t.getStartedAt() == null ? null : f.format(t.getStartedAt()));
        m.put("finishedAt", t.getFinishedAt() == null ? null : f.format(t.getFinishedAt()));
        m.put("total", t.getTotal());
        m.put("ok", t.getOk());
        m.put("failed", t.getFailed());
        m.put("status", t.getStatus());
        m.put("message", t.getMessage());
        m.put("running", marketDataService.isRunning());
        return m;
    }
}
