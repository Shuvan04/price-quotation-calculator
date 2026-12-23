<%@ include file="header.jspf" %>
<h1>Sales &amp; margins</h1>
<c:if test="${not empty result}">
  <div class="notice ${empty result.errors ? 'notice-ok' : 'notice-warn'}" role="status">
    <p>Imported ${result.imported}, skipped ${result.duplicates} already stored, rejected ${result.errors.size()}.</p>
    <c:if test="${not empty result.errors}"><ul><c:forEach var="e" items="${result.errors}"><li><c:out value="${e}"/></li></c:forEach></ul></c:if>
  </div>
</c:if>
<c:if test="${not empty byProduct}">
<dl class="stats">
  <div class="card"><dt>Revenue</dt><dd>${f:money(total.revenue)}</dd></div>
  <div class="card"><dt>Profit</dt><dd class="${total.profit < 0 ? 'loss' : ''}">${f:money(total.profit)}</dd></div>
  <div class="card"><dt>Margin</dt><dd class="${total.profit < 0 ? 'loss' : ''}">${f:percent(total.marginPercent)}</dd></div>
</dl>
</c:if>
<div class="import-layout">
  <form class="card stack" method="post" action="${base}/sales" enctype="multipart/form-data">
    <input type="hidden" name="csrf" value="${csrf}">
    <h2>Import a CSV file</h2>
    <label class="drop" data-drop>
      <input type="file" name="file" accept=".csv,text/csv" required>
      <strong data-file-name>Choose a CSV file or drop it here</strong>
      <span class="hint">sale_ref, sold_on, product, customer, quantity, unit_price</span>
    </label>
    <button class="primary">Import CSV</button>
  </form>
  <form class="card stack" method="post" action="${base}/sales" enctype="multipart/form-data">
    <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="source" value="api">
    <h2>Import from the sales API</h2>
    <p class="muted">Fetches the latest sales. Any already stored are skipped, so you can run it as often as you like.</p>
    <button>Import from sales API</button>
  </form>
</div>

<c:forEach var="report" items="${['Product', 'Customer']}">
  <c:set var="lines" value="${report == 'Product' ? byProduct : byCustomer}"/>
  <section class="card">
    <h2>Profit by ${report.toLowerCase()}</h2>
    <c:choose>
      <c:when test="${empty lines}"><p class="empty">Import sales to see profit here.</p></c:when>
      <c:otherwise>
        <div class="table-wrap rows"><table class="report">
          <thead><tr><th>${report}</th><th class="n">Units</th><th class="n">Revenue</th><th class="n">Cost</th><th class="n">Profit</th><th class="n">Margin</th></tr></thead>
          <tbody><c:forEach var="l" items="${lines}">
            <tr>
              <td><c:out value="${l.name}"/></td>
              <td class="n" data-label="Units">${f:count(l.units)}</td>
              <td class="n" data-label="Revenue">${f:money(l.revenue)}</td>
              <td class="n muted" data-label="Cost">${f:money(l.cost)}</td>
              <td class="n strong ${l.profit < 0 ? 'loss' : ''}" data-label="Profit">${f:money(l.profit)}</td>
              <td class="n ${l.profit < 0 ? 'loss' : ''}" data-label="Margin">${f:percent(l.marginPercent)}</td>
            </tr>
          </c:forEach></tbody>
        </table></div>
      </c:otherwise>
    </c:choose>
  </section>
</c:forEach>
</main>
</body>
</html>
