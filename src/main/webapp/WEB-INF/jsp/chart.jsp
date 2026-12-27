<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>K 线 · <c:out value="${code}"/></title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
</head>
<body>
<div class="topbar">
  <strong>股票 K 线分析与选股系统</strong>
  <a href="${pageContext.request.contextPath}/index">← 返回列表</a>
  <span class="user"><c:out value="${sessionScope.loginUser.username}"/></span>
  <a href="${pageContext.request.contextPath}/logout">退出</a>
</div>

<div class="chart-head">
  <h2 id="stock-title"><c:out value="${code}"/></h2>
  <div class="ind-tabs">
    <button data-ind="ma" class="active">MA</button>
    <button data-ind="macd">MACD</button>
    <button data-ind="rsi">RSI</button>
    <button data-ind="boll">BOLL</button>
  </div>
  <div id="legend" class="legend"></div>
</div>

<div id="chart" class="chart-box"></div>

<script>
  window.APP_CTX = '${pageContext.request.contextPath}';
  window.APP_CODE = '<c:out value="${code}"/>';
</script>
<script src="${pageContext.request.contextPath}/static/js/lightweight-charts.standalone.production.js"></script>
<script src="${pageContext.request.contextPath}/static/js/chart.js"></script>
</body>
</html>
