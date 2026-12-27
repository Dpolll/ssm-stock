<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>出错了</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css?v=2">
</head>
<body class="login-body">
<div class="login-card">
  <h1>请求出错了</h1>
  <p class="sub">状态码：${requestScope['javax.servlet.error.status_code']}</p>
  <p class="sub">${requestScope['javax.servlet.error.message']}</p>
  <p><a href="${pageContext.request.contextPath}/index">返回首页</a></p>
</div>
</body>
</html>
