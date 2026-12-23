<%@ include file="header.jspf" %>
<h1>Products</h1>
<table>
  <tr><th>Name</th><th class="n">Unit price</th><th class="n">Cost price</th></tr>
  <c:forEach var="p" items="${products}">
    <tr><td><c:out value="${p.name}"/></td><td class="n">₹<fmt:formatNumber value="${p.unitPrice}" minFractionDigits="2"/></td><td class="n">₹<fmt:formatNumber value="${p.costPrice}" minFractionDigits="2"/></td></tr>
  </c:forEach>
</table>
<form method="post">
  <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="kind" value="product">
  <label>Name <input name="name" maxlength="100" required></label>
  <label>Unit price <input type="number" name="unitPrice" min="0.01" step="0.01" required></label>
  <label>Cost price <input type="number" name="costPrice" min="0" step="0.01" required></label>
  <button>Add product</button>
</form>

<h1>Customers</h1>
<table>
  <tr><th>Name</th><th>Type</th></tr>
  <c:forEach var="cu" items="${customers}">
    <tr><td><c:out value="${cu.name}"/></td><td><c:out value="${cu.type}"/></td></tr>
  </c:forEach>
</table>
<form method="post">
  <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="kind" value="customer">
  <label>Name <input name="name" maxlength="100" required></label>
  <label>Type <select name="type"><option>RETAIL</option><option>DEALER</option></select></label>
  <button>Add customer</button>
</form>
</body>
</html>
