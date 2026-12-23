<%@ include file="header.jspf" %>
<form class="card stack login" method="post" action="${base}/login">
  <input type="hidden" name="csrf" value="${csrf}">
  <h1>Log in to Quotation Calculator</h1>
  <label class="field">User name <input name="user" autocomplete="username" autocapitalize="none" required autofocus></label>
  <label class="field">Password <input type="password" name="password" autocomplete="current-password" required></label>
  <button class="primary">Log in</button>
</form>
</main>
</body>
</html>
