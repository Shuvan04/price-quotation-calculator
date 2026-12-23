<%@ include file="header.jspf" %>
<c:set var="productId" value="${empty quote ? param.productId : quote.product.id}"/>
<c:set var="customerId" value="${empty quote ? param.customerId : quote.customer.id}"/>
<c:set var="quantity" value="${empty quote ? param.quantity : quote.price.quantity()}"/>
<h1>New quote</h1>
<div class="quote-layout">
  <form class="card stack" method="post" action="${base}/quotes" data-quote-form>
    <input type="hidden" name="csrf" value="${csrf}">
    <label class="field">Product
      <select name="productId">
        <c:forEach var="p" items="${products}"><option value="${p.id}" ${p.id == productId ? 'selected' : ''}><c:out value="${p.name}"/> – ${f:money(p.unitPrice)}</option></c:forEach>
      </select>
    </label>
    <label class="field">Customer
      <select name="customerId">
        <c:forEach var="cu" items="${customers}"><option value="${cu.id}" ${cu.id == customerId ? 'selected' : ''}><c:out value="${cu.name}"/> – ${cu.type == 'DEALER' ? 'Dealer' : 'Retail'}</option></c:forEach>
      </select>
    </label>
    <div class="field">
      <label for="quantity">Quantity</label>
      <input id="quantity" type="number" name="quantity" min="1" max="1000000" inputmode="numeric" placeholder="e.g. 120" value="<c:out value='${quantity}'/>" aria-describedby="quantity-hint" required>
      <div class="chips" data-quantity-chips hidden>
        <button type="button" value="10">10</button><button type="button" value="50">50</button><button type="button" value="100">100</button><button type="button" value="500">500</button>
      </div>
      <p class="hint" id="quantity-hint"><c:forEach var="r" items="${quantityRules}" varStatus="s">${s.first ? '' : ', '}${f:percent(r.percent())} off from ${f:count(r.minQuantity())} units</c:forEach></p>
    </div>
    <button class="primary">Save quote</button>
  </form>

  <section class="card price" aria-label="Price" data-price data-state="${empty quote ? 'empty' : 'ready'}">
    <p class="price-empty" data-message>Enter a quantity to see the price.</p>
    <div class="price-body">
      <p class="price-label" data-label><c:if test="${not empty quote}">Quote #${quote.id} saved</c:if></p>
      <p class="price-total" data-final>${empty quote ? '' : f:money(quote.price.finalPrice())}</p>
      <p class="price-for" data-for><c:if test="${not empty quote}"><c:out value="${quote.product.name}"/> for <c:out value="${quote.customer.name}"/></c:if></p>
      <dl>
        <div><dt data-units><c:if test="${not empty quote}">${f:count(quote.price.quantity())} units × ${f:money(quote.price.unitPrice())}</c:if></dt><dd data-subtotal>${empty quote ? '' : f:money(quote.price.subtotal())}</dd></div>
        <div><dt>Quantity discount <span class="tag" data-quantity-percent>${empty quote ? '' : f:percent(quote.price.quantityDiscountPercent())}</span></dt><dd data-after-quantity>${empty quote ? '' : f:money(quote.price.afterQuantityDiscount())}</dd></div>
        <div><dt>Customer discount on what's left <span class="tag" data-customer-percent>${empty quote ? '' : f:percent(quote.price.customerDiscountPercent())}</span></dt><dd data-after-customer>${empty quote ? '' : f:money(quote.price.finalPrice())}</dd></div>
      </dl>
    </div>
    <p class="sr-only" aria-live="polite" data-announce></p>
  </section>
</div>

<section class="card">
  <h2>Recent quotes</h2>
  <c:choose>
    <c:when test="${empty recent}"><p class="empty">Saved quotes will appear here.</p></c:when>
    <c:otherwise>
      <div class="table-wrap rows"><table class="recent">
        <thead><tr><th>Quote</th><th>Product</th><th>Customer</th><th class="n">Quantity</th><th class="n">Final price</th></tr></thead>
        <tbody>
        <c:forEach var="q" items="${recent}">
          <tr class="linked ${q.id == quote.id ? 'current' : ''}">
            <td><a href="${base}/quotes?id=${q.id}">#${q.id}</a></td>
            <td><c:out value="${q.product.name}"/></td>
            <td><c:out value="${q.customer.name}"/></td>
            <td class="n" data-label="Quantity">${f:count(q.price.quantity())}</td>
            <td class="n strong">${f:money(q.price.finalPrice())}</td>
          </tr>
        </c:forEach>
        </tbody>
      </table></div>
    </c:otherwise>
  </c:choose>
</section>
</main>
</body>
</html>
