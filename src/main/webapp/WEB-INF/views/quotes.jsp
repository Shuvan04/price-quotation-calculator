<%@ include file="header.jspf" %>
<h1>New quote</h1>
<form method="post" action="${pageContext.request.contextPath}/quotes">
  <input type="hidden" name="csrf" value="${csrf}">
  <label>Product
    <select name="productId">
      <c:forEach var="p" items="${products}"><option value="${p.id}"><c:out value="${p.name}"/> (₹<fmt:formatNumber value="${p.unitPrice}" minFractionDigits="2"/>)</option></c:forEach>
    </select>
  </label>
  <label>Customer
    <select name="customerId">
      <c:forEach var="cu" items="${customers}"><option value="${cu.id}"><c:out value="${cu.name}"/> (<c:out value="${cu.type}"/>)</option></c:forEach>
    </select>
  </label>
  <label>Quantity <input type="number" name="quantity" min="1" max="1000000" required></label>
  <button>Get quote</button>
</form>

<c:if test="${not empty quote}">
  <h2>Quote #${quote.id}: <c:out value="${quote.product.name}"/> for <c:out value="${quote.customer.name}"/></h2>
  <table>
    <tr><th>Step</th><th class="n">Amount</th></tr>
    <tr><td>${quote.price.quantity()} units × ₹<fmt:formatNumber value="${quote.price.unitPrice()}" minFractionDigits="2"/></td><td class="n">₹<fmt:formatNumber value="${quote.price.subtotal()}" minFractionDigits="2"/></td></tr>
    <tr><td>Quantity discount of ${quote.price.quantityDiscountPercent()}%</td><td class="n">₹<fmt:formatNumber value="${quote.price.afterQuantityDiscount()}" minFractionDigits="2"/></td></tr>
    <tr><td>Customer discount of ${quote.price.customerDiscountPercent()}% on what's left</td><td class="n"><strong>₹<fmt:formatNumber value="${quote.price.finalPrice()}" minFractionDigits="2"/></strong></td></tr>
  </table>
</c:if>

<h2>Recent quotes</h2>
<table>
  <tr><th>#</th><th>Product</th><th>Customer</th><th class="n">Qty</th><th class="n">Final price</th></tr>
  <c:forEach var="q" items="${recent}">
    <tr>
      <td><a href="?id=${q.id}">${q.id}</a></td>
      <td><c:out value="${q.product.name}"/></td>
      <td><c:out value="${q.customer.name}"/></td>
      <td class="n">${q.price.quantity()}</td>
      <td class="n">₹<fmt:formatNumber value="${q.price.finalPrice()}" minFractionDigits="2"/></td>
    </tr>
  </c:forEach>
</table>
</body>
</html>
