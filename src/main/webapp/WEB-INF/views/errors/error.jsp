<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ include file="../fragments/header.jspf" %>
<main class="page container" id="main-content" data-page="error">
  <section class="surface empty-state error-page">
    <svg class="icon"><use href="#icon-court"/></svg>
    <p class="eyebrow">DUCKY COURT</p>
    <h1>Chúng ta lạc đường một chút.</h1>
    <p class="muted">Trang bạn tìm chưa sẵn sàng. Hãy trở lại trang chủ và thử lại.</p>
    <a class="btn btn-primary" data-route="home" href="${pageContext.request.contextPath}/home">Về trang chủ</a>
  </section>
</main>
<%@ include file="../fragments/footer.jspf" %>
