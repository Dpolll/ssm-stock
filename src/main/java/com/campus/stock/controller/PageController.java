package com.campus.stock.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PageController {

    @GetMapping({"/", "/index"})
    public String index(Model model) {
        model.addAttribute("nav", "index");
        return "index";
    }

    @GetMapping("/chart")
    public String chart(@RequestParam(defaultValue = "600519") String code, Model model) {
        model.addAttribute("code", code);
        model.addAttribute("nav", "chart");
        return "chart";
    }

    @GetMapping("/screen")
    public String screen(Model model) {
        model.addAttribute("nav", "screen");
        return "screen";
    }

    @GetMapping("/watchlist")
    public String watchlist(Model model) {
        model.addAttribute("nav", "watchlist");
        return "watchlist";
    }

    @GetMapping("/admin")
    public String admin(Model model) {
        model.addAttribute("nav", "admin");
        return "admin";
    }
}
