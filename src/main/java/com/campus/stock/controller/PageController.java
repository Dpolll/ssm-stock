package com.campus.stock.controller;

import com.campus.stock.entity.Stock;
import com.campus.stock.mapper.StockMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class PageController {

    @Autowired
    private StockMapper stockMapper;

    @GetMapping({"/", "/index"})
    public String index(@RequestParam(required = false) String keyword, Model model) {
        List<Stock> stocks = stockMapper.search(keyword, 0, 300);
        model.addAttribute("stocks", stocks);
        model.addAttribute("keyword", keyword == null ? "" : keyword);
        model.addAttribute("total", stockMapper.count(keyword));
        return "index";
    }

    @GetMapping("/chart")
    public String chart(@RequestParam(defaultValue = "600519") String code, Model model) {
        model.addAttribute("code", code);
        return "chart";
    }
}
