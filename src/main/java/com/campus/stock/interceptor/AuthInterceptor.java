package com.campus.stock.interceptor;

import com.campus.stock.entity.SysUser;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

/**
 * 登录拦截器：
 *  - 未登录：/api/** 返回 401 JSON；页面 302 到 /login
 *  - /api/admin/** 或 /admin/** 还要 ADMIN 角色，否则 403
 * 在 spring-mvc.xml 里注册，拦截 /api/**、/chart、/admin/**。
 */
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse resp, Object handler)
            throws Exception {
        HttpSession session = req.getSession(false);
        SysUser user = session == null ? null : (SysUser) session.getAttribute("loginUser");

        String ctx = req.getContextPath();
        String path = req.getRequestURI().substring(ctx.length());
        boolean api = path.startsWith("/api/");

        if (user == null) {
            if (api) {
                writeJson(resp, 401, "未登录");
            } else {
                resp.sendRedirect(ctx + "/login");
            }
            return false;
        }

        boolean adminOnly = path.startsWith("/api/admin/") || path.startsWith("/admin/");
        if (adminOnly && !"ADMIN".equals(user.getRole())) {
            if (api) {
                writeJson(resp, 403, "需要管理员权限");
            } else {
                resp.sendError(403);
            }
            return false;
        }
        return true;
    }

    private void writeJson(HttpServletResponse resp, int code, String msg) throws Exception {
        resp.setStatus(code);
        resp.setCharacterEncoding("UTF-8");
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write("{\"code\":" + code + ",\"msg\":\"" + msg + "\",\"data\":null}");
    }
}
