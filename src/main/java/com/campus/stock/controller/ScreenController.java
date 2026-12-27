package com.campus.stock.controller;

import com.campus.stock.common.Result;
import com.campus.stock.service.ScreenService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/screen")
public class ScreenController {

    @Autowired
    private ScreenService screenService;

    /** 策略清单（选股页下拉/卡片）。 */
    @GetMapping("/strategies")
    public Result<List<Map<String, String>>> strategies() {
        List<Map<String, String>> out = new ArrayList<>();
        for (ScreenService.Strategy s : ScreenService.STRATEGIES) {
            Map<String, String> m = new LinkedHashMap<>();
            m.put("key", s.key);
            m.put("name", s.name);
            m.put("desc", s.desc);
            out.add(m);
        }
        return Result.ok(out);
    }

    /** 跑策略：GET /api/screen?strategy=golden_cross */
    @GetMapping
    public Result<Map<String, Object>> screen(@RequestParam String strategy) {
        return Result.ok(screenService.screen(strategy));
    }
}
