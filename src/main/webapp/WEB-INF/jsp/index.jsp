<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8">
  <title>股票列表 · 股票 K 线分析与选股系统</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/static/css/app.css">
</head>
<body>
<div class="topbar">
  <strong>股票 K 线分析与选股系统</strong>
  <form class="search" method="get" action="${pageContext.request.contextPath}/index">
    <input name="keyword" value="<c:out value="${keyword}"/>" placeholder="代码或名称，如 600519 / 茅台">
    <button type="submit">搜索</button>
  </form>

  <c:choose>
    <c:when test="${not empty sessionScope.loginUser}">
      <span class="user"><c:out value="${sessionScope.loginUser.username}"/>（${sessionScope.loginUser.role}）</span>
      <a href="${pageContext.request.contextPath}/logout">退出</a>
    </c:when>
    <c:otherwise>
      <span class="user">未登录</span>
      <a href="${pageContext.request.contextPath}/login">登录</a>
    </c:otherwise>
  </c:choose>
</div>

<div class="page">
  <h2>股票池（共 ${total} 只）</h2>
  <table class="grid">
    <thead>
      <tr><th>代码</th><th>名称</th><th>市场</th><th>沪深300</th><th></th></tr>
    </thead>
    <tbody>
      <c:forEach var="s" items="${stocks}">
        <tr>
          <td>${s.code}</td>
          <td><c:out value="${s.name}"/></td>
          <td>
            <c:choose>
              <c:when test="${s.market == 1}">上交所</c:when>
              <c:otherwise>深交所</c:otherwise>
            </c:choose>
          </td>
          <td><c:choose><c:when test="${s.hs300 == 1}">是</c:when><c:otherwise>否</c:otherwise></c:choose></td>
          <td><a href="${pageContext.request.contextPath}/chart?code=${s.code}">看 K 线 →</a></td>
        </tr>
      </c:forEach>
      <c:if test="${empty stocks}">
        <tr><td colspan="5">没有匹配的股票。先跑一次抓取，或清空搜索词。</td></tr>
      </c:if>
    </tbody>
  </table>
</div>
</body>
</html>
