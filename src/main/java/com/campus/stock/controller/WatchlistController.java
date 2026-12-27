package com.campus.stock.controller;

import com.campus.stock.common.Result;
import com.campus.stock.entity.Stock;
import com.campus.stock.entity.StockDaily;
import com.campus.stock.entity.SysUser;
import com.campus.stock.mapper.StockDailyMapper;
import com.campus.stock.mapper.StockMapper;
import com.campus.stock.mapper.WatchlistMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 自选股：列表 / 添加 / 删除（都需要登录）。 */
@RestController
@RequestMapping("/api/watchlist")
public class WatchlistController {

    @Autowired
    private WatchlistMapper watchlistMapper;
    @Autowired
    private StockDailyMapper dailyMapper;
    @Autowired
    private StockMapper stockMapper;

    @GetMapping
    public Result<List<Map<String, Object>>> list(HttpSession session) {
        SysUser u = (SysUser) session.getAttribute("loginUser");
        List<Map<String, Object>> rows = new ArrayList<>();
        if (u == null) {
            return Result.ok(rows);
        }
        for (Stock st : watchlistMapper.listByUser(u.getId())) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("code", st.getCode());
            m.put("name", st.getName());
            List<StockDaily> last = dailyMapper.selectByCode(st.getCode(), 1);
            if (!last.isEmpty()) {
                StockDaily d = last.get(0);
                m.put("close", d.getClose());
                m.put("pctChg", d.getPctChg());
                m.put("amount", d.getAmount());
                m.put("date", d.getTradeDate() == null ? null : d.getTradeDate().toString());
            }
            rows.add(m);
        }
        return Result.ok(rows);
    }

    @PostMapping
    public Result<Void> add(@RequestParam String code, HttpSession session) {
        SysUser u = (SysUser) session.getAttribute("loginUser");
        if (u == null) {
            return Result.fail(401, "未登录");
        }
        String c = code == null ? "" : code.trim();
        if (!c.matches("\\d{6}")) {
            return Result.fail(400, "股票代码应为 6 位数字");
        }
        if (stockMapper.findByCode(c) == null) {
            return Result.fail(404, "股票不存在：" + c);
        }
        watchlistMapper.add(u.getId(), c);
        return Result.<Void>ok(null);
    }

    @DeleteMapping("/{code}")
    public Result<Void> remove(@PathVariable String code, HttpSession session) {
        SysUser u = (SysUser) session.getAttribute("loginUser");
        if (u == null) {
            return Result.fail(401, "未登录");
        }
        watchlistMapper.remove(u.getId(), code);
        return Result.<Void>ok(null);
    }
}
