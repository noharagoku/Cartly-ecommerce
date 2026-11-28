const API_BASE = "";
const GST_RATE = 0.05;
let products = [];
let cart = [];

const productGrid = document.getElementById("productGrid");
const cartItems = document.getElementById("cartItems");
const cartCount = document.getElementById("cartCount");
const subtotalEl = document.getElementById("subtotal");
const gstEl = document.getElementById("gst");
const grandTotalEl = document.getElementById("grandTotal");
const messageEl = document.getElementById("message");

const money = amount => "₹" + Number(amount).toLocaleString("en-IN", {
  minimumFractionDigits: 2, maximumFractionDigits: 2
});

async function loadProducts() {
  try {
    const response = await fetch(`${API_BASE}/api/products`);
    if (!response.ok) throw new Error("Could not load products.");
    const data = await response.json();
    products = data.products;
    renderProducts();
    document.getElementById("productCount").textContent = `${products.length} products`;
  } catch (error) {
    productGrid.innerHTML = `<div class="loading-card">Could not connect to the Java server. Please start the server and refresh.</div>`;
  }
}

function renderProducts() {
  productGrid.innerHTML = products.map(product => `
    <article class="product-card">
      <div class="product-art"><span>${product.emoji}</span></div>
      <div class="product-category">${product.category}</div>
      <h3>${escapeHtml(product.name)}</h3>
      <p class="product-description">${escapeHtml(product.description)}</p>
      <div class="product-bottom">
        <span class="price">${money(product.price)}</span>
        <button class="add-btn" data-add="${product.id}">+ Add to cart</button>
      </div>
    </article>`).join("");
}

function escapeHtml(value) {
  return String(value).replace(/[&<>"']/g, char => ({
    "&":"&amp;", "<":"&lt;", ">":"&gt;", '"':"&quot;", "'":"&#39;"
  })[char]);
}

function addToCart(id) {
  const existing = cart.find(item => item.id === id);
  if (existing) {
    if (existing.quantity < 99) existing.quantity++;
  } else {
    cart.push({ id, quantity: 1 });
  }
  messageEl.textContent = "";
  renderCart();
}

function changeQuantity(id, change) {
  const item = cart.find(entry => entry.id === id);
  if (!item) return;
  item.quantity += change;
  if (item.quantity <= 0) cart = cart.filter(entry => entry.id !== id);
  if (item.quantity > 99) item.quantity = 99;
  renderCart();
}

function removeFromCart(id) {
  cart = cart.filter(item => item.id !== id);
  renderCart();
}

function getCartSubtotal() {
  return cart.reduce((sum, item) => {
    const product = products.find(p => p.id === item.id);
    return sum + (product ? product.price * item.quantity : 0);
  }, 0);
}

function renderCart() {
  const count = cart.reduce((sum, item) => sum + item.quantity, 0);
  cartCount.textContent = count;

  if (cart.length === 0) {
    cartItems.innerHTML = `<div class="empty-state"><span>🛒</span><b>Your cart is waiting</b><p>Add a product to get started.</p></div>`;
  } else {
    cartItems.innerHTML = cart.map(item => {
      const product = products.find(p => p.id === item.id);
      return `<div class="cart-row">
        <div class="mini-art">${product.emoji}</div>
        <div>
          <h4>${escapeHtml(product.name)}</h4>
          <small>${money(product.price)} each</small>
          <div class="quantity">
            <button data-minus="${item.id}" aria-label="Decrease quantity">−</button>
            <b>${item.quantity}</b>
            <button data-plus="${item.id}" aria-label="Increase quantity">+</button>
            <button class="remove-btn" data-remove="${item.id}">Remove</button>
          </div>
        </div>
        <span class="row-total">${money(product.price * item.quantity)}</span>
      </div>`;
    }).join("");
  }

  const subtotal = getCartSubtotal();
  const gst = subtotal * GST_RATE;
  subtotalEl.textContent = money(subtotal);
  gstEl.textContent = money(gst);
  grandTotalEl.textContent = money(subtotal + gst);
}

async function generateBill() {
  messageEl.textContent = "";
  if (cart.length === 0) {
    messageEl.textContent = "Please add at least one product to your cart.";
    return;
  }

  const customer = document.getElementById("customerName").value.trim() || "Guest Customer";
  const button = document.getElementById("generateBill");
  button.disabled = true;
  button.textContent = "Preparing bill…";

  try {
    const response = await fetch(`${API_BASE}/api/bill`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ customer, items: cart })
    });
    const bill = await response.json();
    if (!response.ok) throw new Error(bill.error || "Unable to generate bill.");
    showInvoice(bill);
  } catch (error) {
    messageEl.textContent = error.message;
  } finally {
    button.disabled = false;
    button.innerHTML = 'Generate bill <span>→</span>';
  }
}

function showInvoice(bill) {
  document.getElementById("billCustomer").textContent = bill.customer;
  document.getElementById("invoiceNumber").textContent =
    "#CART-" + String(Date.now()).slice(-6);
  document.getElementById("invoiceRows").innerHTML = bill.items.map(item => `
    <tr><td>${escapeHtml(item.name)}</td><td>${item.quantity}</td><td>${money(item.lineTotal)}</td></tr>
  `).join("");
  document.getElementById("billSubtotal").textContent = money(bill.subtotal);
  document.getElementById("billGst").textContent = money(bill.gst);
  document.getElementById("billTotal").textContent = money(bill.total);
  document.getElementById("billModal").classList.remove("hidden");
}

productGrid.addEventListener("click", event => {
  const button = event.target.closest("[data-add]");
  if (button) addToCart(Number(button.dataset.add));
});
cartItems.addEventListener("click", event => {
  const target = event.target;
  if (target.dataset.plus) changeQuantity(Number(target.dataset.plus), 1);
  if (target.dataset.minus) changeQuantity(Number(target.dataset.minus), -1);
  if (target.dataset.remove) removeFromCart(Number(target.dataset.remove));
});
document.getElementById("generateBill").addEventListener("click", generateBill);
document.getElementById("cartJump").addEventListener("click", () =>
  document.getElementById("cart").scrollIntoView({ behavior: "smooth" }));
document.getElementById("closeBill").addEventListener("click", () =>
  document.getElementById("billModal").classList.add("hidden"));
document.getElementById("printBill").addEventListener("click", () => window.print());
document.getElementById("billModal").addEventListener("click", event => {
  if (event.target.id === "billModal") event.currentTarget.classList.add("hidden");
});

loadProducts();
renderCart();
