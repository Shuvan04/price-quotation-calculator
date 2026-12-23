<%@ include file="header.jspf" %>
<h1>Import sales</h1>
<form method="post" enctype="multipart/form-data">
  <input type="hidden" name="csrf" value="${csrf}">
  <label>CSV file <input type="file" name="file" accept=".csv" required></label>
  <button>Import CSV</button>
</form>
<form method="post" enctype="multipart/form-data">
  <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="source" value="api">
  <button>Import from sales API</button>
</form>
<c:if test="${not empty result}">
  <p>Imported ${result.imported}, skipped ${result.duplicates} already stored, rejected ${result.errors.size()}.</p>
  <ul class="error"><c:forEach var="e" items="${result.errors}"><li><c:out value="${e}"/></li></c:forEach></ul>
</c:if>

<c:forEach var="report" items="${['Product', 'Customer']}">
  <h2>Profit by ${report.toLowerCase()}</h2>
  <table>
    <tr><th>${report}</th><th class="n">Units</th><th class="n">Revenue</th><th class="n">Cost</th><th class="n">Profit</th><th class="n">Margin</th></tr>
    <c:forEach var="l" items="${report == 'Product' ? byProduct : byCustomer}">
      <tr>
        <td><c:out value="${l.name}"/></td>
        <td class="n">${l.units}</td>
        <td class="n">₹<fmt:formatNumber value="${l.revenue}" minFractionDigits="2"/></td>
        <td class="n">₹<fmt:formatNumber value="${l.cost}" minFractionDigits="2"/></td>
        <td class="n">₹<fmt:formatNumber value="${l.profit}" minFractionDigits="2"/></td>
        <td class="n">${empty l.marginPercent ? '–' : l.marginPercent}<c:if test="${not empty l.marginPercent}">%</c:if></td>
      </tr>
    </c:forEach>
  </table>
</c:forEach>
</body>
</html>
