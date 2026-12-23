<%@ include file="header.jspf" %>
<%-- Never prints the exception: the details go to the server log only. --%>
<c:set var="status" value="${requestScope['jakarta.servlet.error.status_code']}"/>
<section class="card stack message">
  <c:choose>
    <c:when test="${status == 404}"><h1>Not found</h1><p>We couldn't find that page or quote.</p></c:when>
    <c:when test="${status == 403 or status == 413}"><h1>That didn't go through</h1><p><c:out value="${requestScope['jakarta.servlet.error.message']}"/></p></c:when>
    <c:otherwise><h1>Something went wrong</h1><p>Please try again. If it keeps happening, check that the database is running.</p></c:otherwise>
  </c:choose>
  <a class="button primary" href="${base}/quotes">Go to Quotes</a>
</section>
</main>
</body>
</html>
