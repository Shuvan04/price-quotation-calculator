<%@ include file="header.jspf" %>
<h1>Catalogue</h1>
<div class="columns">
  <section class="card">
    <h2>Products</h2>
    <div class="table-wrap"><table>
      <thead><tr><th>Name</th><th class="n">Unit price</th><th class="n">Cost price</th></tr></thead>
      <tbody><c:forEach var="p" items="${products}">
        <tr><td><c:out value="${p.name}"/></td><td class="n">${f:money(p.unitPrice)}</td><td class="n muted">${f:money(p.costPrice)}</td></tr>
      </c:forEach></tbody>
    </table></div>
    <form class="add" method="post" action="${base}/catalog">
      <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="kind" value="product">
      <h3>Add a product</h3>
      <label class="field full">Name <input name="name" maxlength="100" required></label>
      <label class="field">Unit price (₹) <input type="number" name="unitPrice" min="0.01" max="10000000" step="0.01" inputmode="decimal" required></label>
      <label class="field">Cost price (₹) <input type="number" name="costPrice" min="0" max="10000000" step="0.01" inputmode="decimal" required></label>
      <button class="primary">Add product</button>
    </form>
  </section>

  <section class="card">
    <h2>Customers</h2>
    <div class="table-wrap"><table>
      <thead><tr><th>Name</th><th>Type</th></tr></thead>
      <tbody><c:forEach var="cu" items="${customers}">
        <tr><td><c:out value="${cu.name}"/></td><td><span class="tag ${cu.type == 'DEALER' ? '' : 'tag-plain'}">${cu.type == 'DEALER' ? 'Dealer' : 'Retail'}</span></td></tr>
      </c:forEach></tbody>
    </table></div>
    <form class="add" method="post" action="${base}/catalog">
      <input type="hidden" name="csrf" value="${csrf}"><input type="hidden" name="kind" value="customer">
      <h3>Add a customer</h3>
      <label class="field full">Name <input name="name" maxlength="100" required></label>
      <label class="field full">Type <select name="type"><option value="RETAIL">Retail</option><option value="DEALER">Dealer</option></select></label>
      <button class="primary">Add customer</button>
    </form>
  </section>
</div>
</main>
</body>
</html>
