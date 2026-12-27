package com.campus.stock.controller;

import com.campus.stock.common.Result;
import com.campus.stock.entity.Stock;
import com.campus.stock.entity.SysUser;
import com.campus.stock.mapper.StockMapper;
import com.campus.stock.service.KlineService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class KlineApiController {

    @Autowired
    private KlineService klineService;
    @Autowired
    private StockMapper stockMapper;

    /** K 线 + 指标（indicator: ma | macd | rsi | boll）。 */
    @GetMapping("/kline")
    public Result<Map<String, Object>> kline(@RequestParam(defaultValue = "600519") String code,
                                            @RequestParam(defaultValue = "ma") String indicator) {
        return Result.ok(klineService.build(code, indicator));
    }

    /** 股票搜索 + 分页。 */
    @GetMapping("/stocks")
    public Result<Map<String, Object>> stocks(@RequestParam(required = false) String keyword,
                                              @RequestParam(defaultValue = "1") int page,
                                              @RequestParam(defaultValue = "20") int size) {
        if (page < 1) {
            page = 1;
        }
        if (size < 1 || size > 200) {
            size = 20;
        }
        List<Stock> list = stockMapper.search(keyword, (page - 1) * size, size);

        List<Map<String, Object>> rows = new ArrayList<>(list.size());
        for (Stock s : list) {
            Map<String, Object> r = new LinkedHashMap<>();
            r.put("code", s.getCode());
            r.put("name", s.getName());
            r.put("market", s.getMarket());
            r.put("hs300", s.getHs300());
            rows.add(r);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("list", rows);
        data.put("total", stockMapper.count(keyword));
        data.put("page", page);
        data.put("size", size);
        return Result.ok(data);
    }

    /** 当前登录人。 */
    @GetMapping("/me")
    public Result<Map<String, Object>> me(HttpSession session) {
        SysUser u = (SysUser) session.getAttribute("loginUser");
        Map<String, Object> m = new LinkedHashMap<>();
        if (u != null) {
            m.put("username", u.getUsername());
            m.put("role", u.getRole());
        }
        return Result.ok(m);
    }
}
