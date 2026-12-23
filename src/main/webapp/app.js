// Every page works without this file. It adds live pricing, drag and drop, and button feedback.
const calm = matchMedia('(prefers-reduced-motion: reduce)').matches;
const rupees = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });
const count = new Intl.NumberFormat('en-IN');

const form = document.querySelector('[data-quote-form]');
if (form) livePricing(form, document.querySelector('[data-price]'));

function livePricing(form, card) {
  const quantity = form.elements.quantity;
  const chips = form.querySelector('[data-quantity-chips]');
  const set = (name, text) => { card.querySelector(`[data-${name}]`).textContent = text; };
  let timer, request, frame, shown = 0;

  chips.hidden = false;
  chips.addEventListener('click', event => {
    if (event.target.value) { quantity.value = event.target.value; schedule(); }
  });
  form.addEventListener('input', schedule);
  markChip();
  if (quantity.value && card.dataset.state === 'empty') update();

  function markChip() {
    for (const chip of chips.children) chip.setAttribute('aria-pressed', chip.value === quantity.value);
  }

  function schedule() {
    markChip();
    clearTimeout(timer);
    timer = setTimeout(update, 150);
  }

  function message(text) {
    cancelAnimationFrame(frame);
    shown = 0;
    set('message', text);
    set('announce', text);
    card.dataset.state = 'empty';
  }

  async function update() {
    request?.abort();
    if (!quantity.value) return message('Enter a quantity to see the price.');
    if (!quantity.checkValidity()) return message('Enter a whole number from 1 to 10,00,000.');
    const current = request = new AbortController();
    try {
      const query = new URLSearchParams({
        productId: form.elements.productId.value,
        customerId: form.elements.customerId.value,
        quantity: quantity.value,
      });
      const response = await fetch(`${document.body.dataset.base}/api/quote?${query}`, { signal: current.signal });
      const quote = await response.json();
      if (current !== request) return;
      if (response.status === 401) return location.assign(`${document.body.dataset.base}/login`);
      if (!response.ok) return message(quote.error);
      show(quote);
    } catch (error) {
      if (error.name !== 'AbortError') message('Could not get a price. Check that the app is running.');
    }
  }

  function show({ product, customer, price }) {
    set('label', 'Live price, not saved yet');
    set('for', `${product.name} for ${customer.name}`);
    set('units', `${count.format(price.quantity)} units × ${rupees.format(price.unitPrice)}`);
    set('subtotal', rupees.format(price.subtotal));
    set('quantity-percent', `${price.quantityDiscountPercent}%`);
    set('after-quantity', rupees.format(price.afterQuantityDiscount));
    set('customer-percent', `${price.customerDiscountPercent}%`);
    set('after-customer', rupees.format(price.finalPrice));
    set('announce', `Price ${rupees.format(price.finalPrice)}`);
    card.dataset.state = 'ready';
    countTo(price.finalPrice);
  }

  function countTo(target) {
    cancelAnimationFrame(frame);
    const from = shown, start = performance.now();
    if (calm || document.hidden) { shown = target; set('final', rupees.format(target)); return; }
    frame = requestAnimationFrame(function step(now) {
      const t = Math.min(Math.max((now - start) / 350, 0), 1);
      shown = t === 1 ? target : from + (target - from) * (1 - (1 - t) ** 3);
      set('final', rupees.format(shown));
      if (t < 1) frame = requestAnimationFrame(step);
    });
  }
}

for (const drop of document.querySelectorAll('[data-drop]')) {
  const input = drop.querySelector('input');
  const name = drop.querySelector('[data-file-name]');
  const prompt = name.textContent;
  const refresh = () => {
    name.textContent = input.files[0]?.name ?? prompt;
    drop.classList.toggle('filled', input.files.length > 0);
    input.setCustomValidity(input.files[0]?.size > 2_000_000 ? 'Choose a file smaller than 2 MB.' : '');
  };
  input.addEventListener('change', refresh);
  drop.addEventListener('dragover', event => { event.preventDefault(); drop.classList.add('over'); });
  drop.addEventListener('dragleave', () => drop.classList.remove('over'));
  drop.addEventListener('drop', event => {
    event.preventDefault();
    drop.classList.remove('over');
    if (event.dataTransfer.files.length) { input.files = event.dataTransfer.files; refresh(); }
  });
}

// Show progress and stop double submits. Undone if the browser restores the page with Back.
document.addEventListener('submit', event => {
  const button = event.target.querySelector('button:not([type=button])');
  if (button) { button.disabled = true; button.classList.add('busy'); }
});
addEventListener('pageshow', () => {
  for (const button of document.querySelectorAll('button.busy')) { button.disabled = false; button.classList.remove('busy'); }
});
