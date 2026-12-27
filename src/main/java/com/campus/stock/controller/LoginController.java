package com.campus.stock.controller;

import com.campus.stock.entity.SysUser;
import com.campus.stock.mapper.SysUserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

@Controller
public class LoginController {

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Autowired
    private SysUserMapper userMapper;

    @GetMapping("/login")
    public String loginPage(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null && s.getAttribute("loginUser") != null) {
            return "redirect:/index";
        }
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String username, @RequestParam String password,
                          HttpServletRequest req, Model model) {
        SysUser u = userMapper.findByUsername(username);
        if (u == null || !encoder.matches(password, u.getPassword())) {
            model.addAttribute("error", "用户名或密码错误");
            model.addAttribute("username", username);
            return "login";
        }
        HttpSession session = req.getSession(true);
        session.setAttribute("loginUser", u);
        return "redirect:/index";
    }

    @GetMapping("/logout")
    public String logout(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        if (s != null) {
            s.invalidate();
        }
        return "redirect:/login";
    }
}
