<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>登录 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
</head>
<body class="login-body">
<div class="login-card">
  <h1>股票 K 线分析与选股系统</h1>
  <p class="sub">基于 SSM · 沪深300 · 日线前复权</p>

  <c:if test="${not empty error}">
    <div class="err"><c:out value="${error}"/></div>
  </c:if>

  <form method="post" action="${pageContext.request.contextPath}/login">
    <label for="username">用户名</label>
    <input id="username" name="username" value="<c:out value="${username}"/>" required autofocus>
    <label for="password">密码</label>
    <input id="password" name="password" type="password" required>
    <button type="submit">登 录</button>
  </form>

  <p class="hint">初始账号 admin / admin123，密码哈希见 02_seed.sql</p>
</div>
</body>
</html>
