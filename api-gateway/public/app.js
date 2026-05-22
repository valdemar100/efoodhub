const state = {
  products: [],
  ingredients: [],
  role: null,
  operator: '',
  session: ''
};

const roleNames = {
  cliente: 'Cliente',
  atendente: 'Atendente',
  produtor: 'Produtor',
  gerente: 'Gerente',
  entregador: 'Entregador'
};

const loginView = document.querySelector('#login-view');
const workspace = document.querySelector('#workspace');
const sessionLabel = document.querySelector('#session-label');
const logoutButton = document.querySelector('#logout-button');
const emptyTemplate = document.querySelector('#empty-template');
const loginForm = document.querySelector('#login-form');
const loginMessage = document.querySelector('#login-message');

async function api(path, options = {}) {
  const response = await fetch(`/api${path}`, {
    ...options,
    headers: {
      'content-type': 'application/json',
      authorization: `Bearer ${state.session}`,
      ...(options.headers || {})
    }
  });
  const body = await response.json().catch(() => ({}));

  if (!response.ok) {
    throw new Error(body.erro || 'Falha na operacao.');
  }

  return body;
}

function escapeHtml(value) {
  return String(value ?? '')
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;');
}

function currency(value) {
  return Number(value || 0).toLocaleString('pt-BR', {
    style: 'currency',
    currency: 'BRL'
  });
}

function dateTime(value) {
  return value ? new Date(value).toLocaleString('pt-BR') : '';
}

function showEmpty(container) {
  container.replaceChildren(emptyTemplate.content.cloneNode(true));
}

function orderItems(order) {
  return order.itens
    .map((item) => `${escapeHtml(item.quantidade)}x ${escapeHtml(item.produto)}`)
    .join(', ');
}

function orderRecord(order, actions = '') {
  return `
    <article class="record ${order.status === 'FEITO' ? 'done' : ''}">
      <strong>${escapeHtml(order.numeroPedido)} - ${escapeHtml(order.status)}</strong>
      <div>${orderItems(order)}</div>
      <div class="meta">
        <span>${currency(order.valorTotal)}</span>
        <span>${dateTime(order.dataHora)}</span>
        <span>${escapeHtml(order.cliente?.nome || 'Cliente nao informado')}</span>
        <span>ID: ${escapeHtml(order.id)}</span>
      </div>
      ${order.observacoes ? `<div>${escapeHtml(order.observacoes)}</div>` : ''}
      ${actions}
    </article>
  `;
}

function setRole(role) {
  state.role = role;

  for (const panel of document.querySelectorAll('.role-panel')) {
    panel.hidden = panel.id !== `${role}-panel`;
  }
}

async function startRole(role) {
  if (role === 'cliente') {
    return loadProducts();
  }

  if (role === 'atendente') {
    await loadProducts();
    return loadRecentOrders();
  }

  if (role === 'produtor') {
    return Promise.all([loadPendingOrders(), loadStock()]);
  }

  if (role === 'entregador') {
    return loadDeliveries();
  }
}

function enterInterface(user, session) {
  state.operator = user.nome;
  state.session = session;
  loginView.hidden = true;
  workspace.hidden = false;
  logoutButton.hidden = false;
  sessionLabel.textContent = `${roleNames[user.perfil]}: ${user.nome}`;
  setRole(user.perfil);
}

async function loadProducts() {
  state.products = await api('/produtos');

  for (const select of document.querySelectorAll('[data-product-select]')) {
    select.innerHTML = state.products
      .map((product) => `<option value="${escapeHtml(product.id)}">${escapeHtml(product.nome)} - ${currency(product.preco)}</option>`)
      .join('');
  }
}

async function submitOrder(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const output = form.querySelector('[data-order-result]');
  const data = new FormData(form);
  output.textContent = '';

  try {
    const result = await api('/pedidos', {
      method: 'POST',
      body: JSON.stringify({
        cliente: {
          nome: data.get('nome'),
          telefone: data.get('telefone'),
          endereco: data.get('endereco')
        },
        itens: [{
          produtoId: data.get('produtoId'),
          quantidade: Number(data.get('quantidade'))
        }],
        observacoes: data.get('observacoes')
      })
    });

    output.textContent = `${result.pedido.numeroPedido} salvo. ID: ${result.pedido.id}`;
    form.reset();
    form.querySelector('[name="quantidade"]').value = '1';
    await loadRecentOrders();
  } catch (error) {
    output.textContent = error.message;
  }
}

async function trackOrder(event) {
  event.preventDefault();
  const container = document.querySelector('#client-order-detail');
  const pedidoId = new FormData(event.currentTarget).get('pedidoId');
  container.textContent = '';

  try {
    const [order, delivery] = await Promise.all([
      api(`/pedidos/${encodeURIComponent(pedidoId)}`),
      api(`/entregas/${encodeURIComponent(pedidoId)}`).catch(() => null)
    ]);

    container.innerHTML = orderRecord(order, delivery
      ? `<div class="meta"><span>Entrega: ${escapeHtml(delivery.status)}</span></div>`
      : '');
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

async function loadRecentOrders() {
  const container = document.querySelector('#attendant-orders');

  try {
    const orders = await api('/pedidos');

    if (!orders.length) {
      return showEmpty(container);
    }

    container.innerHTML = orders.slice(0, 8).map((order) => orderRecord(order)).join('');
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

async function loadPendingOrders() {
  const container = document.querySelector('#pending-orders');

  try {
    const orders = await api('/pedidos?status=PENDENTE');

    if (!orders.length) {
      return showEmpty(container);
    }

    container.innerHTML = orders.map((order) => orderRecord(order, `
      <div class="inline-actions">
        <button type="button" data-finish-order="${escapeHtml(order.id)}">Pedido feito</button>
      </div>
    `)).join('');
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

async function finishOrder(event) {
  const button = event.target.closest('[data-finish-order]');

  if (!button) {
    return;
  }

  button.disabled = true;

  try {
    await api(`/pedidos/${encodeURIComponent(button.dataset.finishOrder)}/concluir`, {
      method: 'PATCH',
      body: '{}'
    });
    await Promise.all([loadPendingOrders(), loadStock()]);
  } catch (error) {
    button.disabled = false;
    button.textContent = error.message;
  }
}

async function loadStock() {
  const container = document.querySelector('#stock-list');
  const ingredientSelect = document.querySelector('#ingredient-select');

  try {
    state.ingredients = await api('/ingredientes');

    if (!state.ingredients.length) {
      showEmpty(container);
      ingredientSelect.innerHTML = '';
      return;
    }

    container.innerHTML = state.ingredients.map((ingredient) => `
      <article class="record ${ingredient.baixo ? 'low' : ''}">
        <strong>${escapeHtml(ingredient.nome)}</strong>
        <div class="meta">
          <span>${escapeHtml(ingredient.quantidade)} ${escapeHtml(ingredient.unidadeMedida)}</span>
          <span>Minimo: ${escapeHtml(ingredient.quantidadeMinima)}</span>
        </div>
      </article>
    `).join('');

    ingredientSelect.innerHTML = state.ingredients
      .map((ingredient) => `<option value="${escapeHtml(ingredient.id)}">${escapeHtml(ingredient.nome)}</option>`)
      .join('');
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

async function restock(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const data = new FormData(form);

  await api('/ingredientes', {
    method: 'POST',
    body: JSON.stringify({
      id: data.get('id'),
      quantidade: Number(data.get('quantidade'))
    })
  });

  form.reset();
  await loadStock();
}

async function addIngredient(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const data = new FormData(form);

  await api('/ingredientes', {
    method: 'POST',
    body: JSON.stringify({
      nome: data.get('nome'),
      unidadeMedida: data.get('unidadeMedida'),
      quantidade: Number(data.get('quantidade')),
      quantidadeMinima: Number(data.get('quantidadeMinima'))
    })
  });

  form.reset();
  await loadStock();
}

function ranking(items) {
  if (!items.length) {
    return '<li>Sem vendas.</li>';
  }

  return items
    .map((item) => `<li>${escapeHtml(item.produto)}: ${escapeHtml(item.quantidade)} unidades, ${currency(item.faturamento)}</li>`)
    .join('');
}

function hours(items) {
  if (!items.length) {
    return '<li>Sem pedidos.</li>';
  }

  return items
    .map((item) => `<li>${escapeHtml(item.faixa)}: ${escapeHtml(item.totalPedidos)} pedidos</li>`)
    .join('');
}

async function loadReport(event) {
  event.preventDefault();
  const container = document.querySelector('#daily-report');
  const date = new FormData(event.currentTarget).get('data');

  try {
    const report = await api(`/relatorios/diario?data=${encodeURIComponent(date)}`);

    container.innerHTML = `
      <div class="metric"><span>Pedidos feitos</span><strong>${escapeHtml(report.totalPedidos)}</strong></div>
      <div class="metric"><span>Faturamento</span><strong>${currency(report.faturamentoTotal)}</strong></div>
      <div class="metric"><span>Estoque baixo</span><strong>${escapeHtml(report.estoqueBaixo.length)}</strong></div>
      <div class="report-block"><strong>Produtos mais vendidos</strong><ul>${ranking(report.produtosMaisVendidos)}</ul></div>
      <div class="report-block"><strong>Horario de pico</strong><ul>${hours(report.horarioPico)}</ul></div>
      <div class="report-block"><strong>Ingredientes abaixo do minimo</strong><ul>${
        report.estoqueBaixo.length
          ? report.estoqueBaixo.map((item) => `<li>${escapeHtml(item.nome)}: ${escapeHtml(item.quantidade)} ${escapeHtml(item.unidadeMedida)}</li>`).join('')
          : '<li>Sem alerta.</li>'
      }</ul></div>
    `;
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

function deliveryRecord(delivery) {
  return `
    <article class="record ${delivery.status === 'ENTREGUE' ? 'done' : ''}">
      <strong>Pedido ${escapeHtml(delivery.pedidoId)}</strong>
      <div class="meta">
        <span>${escapeHtml(delivery.status)}</span>
        <span>Criada: ${dateTime(delivery.criadoEm)}</span>
      </div>
      <form class="inline-form" data-delivery-form="${escapeHtml(delivery.id)}">
        <label>Status
          <select class="status-select" name="status">
            <option ${delivery.status === 'PREPARANDO' ? 'selected' : ''}>PREPARANDO</option>
            <option ${delivery.status === 'SAIU_PARA_ENTREGA' ? 'selected' : ''}>SAIU_PARA_ENTREGA</option>
            <option ${delivery.status === 'ENTREGUE' ? 'selected' : ''}>ENTREGUE</option>
          </select>
        </label>
        <button type="submit">Atualizar</button>
      </form>
    </article>
  `;
}

async function loadDeliveries() {
  const container = document.querySelector('#delivery-list');

  try {
    const deliveries = await api('/entregas');

    if (!deliveries.length) {
      return showEmpty(container);
    }

    container.innerHTML = deliveries.map(deliveryRecord).join('');
  } catch (error) {
    container.innerHTML = `<p class="empty">${escapeHtml(error.message)}</p>`;
  }
}

async function updateDelivery(event) {
  const form = event.target.closest('[data-delivery-form]');

  if (!form) {
    return;
  }

  event.preventDefault();
  const data = new FormData(form);

  await api(`/entregas/${encodeURIComponent(form.dataset.deliveryForm)}/status`, {
    method: 'PATCH',
    body: JSON.stringify({ status: data.get('status') })
  });

  await loadDeliveries();
}

loginForm.addEventListener('submit', async (event) => {
  event.preventDefault();
  const formElement = event.currentTarget;
  const button = formElement.querySelector('button');
  const form = new FormData(formElement);
  loginMessage.textContent = '';
  button.disabled = true;

  try {
    const response = await fetch('/auth/login', {
      method: 'POST',
      headers: {
        'content-type': 'application/json'
      },
      body: JSON.stringify({
        usuario: form.get('usuario'),
        senha: form.get('senha')
      })
    });
    const result = await response.json().catch(() => ({}));

    if (!response.ok) {
      throw new Error(result.erro || 'Falha no login.');
    }

    enterInterface(result.usuario, result.sessao);
    formElement.reset();
    await startRole(result.usuario.perfil);
  } catch (error) {
    loginMessage.textContent = error.message;
  } finally {
    button.disabled = false;
  }
});

logoutButton.addEventListener('click', () => {
  state.role = null;
  state.operator = '';
  state.session = '';
  workspace.hidden = true;
  loginView.hidden = false;
  logoutButton.hidden = true;
  sessionLabel.textContent = 'Acesso operacional';
  loginMessage.textContent = '';
  loginForm.reset();
});

for (const form of document.querySelectorAll('[data-order-form]')) {
  form.addEventListener('submit', submitOrder);
}

document.querySelector('#track-order-form').addEventListener('submit', trackOrder);
document.querySelector('#load-orders-button').addEventListener('click', loadRecentOrders);
document.querySelector('#load-pending-button').addEventListener('click', loadPendingOrders);
document.querySelector('#pending-orders').addEventListener('click', finishOrder);
document.querySelector('#load-stock-button').addEventListener('click', loadStock);
document.querySelector('#restock-form').addEventListener('submit', restock);
document.querySelector('#new-ingredient-form').addEventListener('submit', addIngredient);
document.querySelector('#report-form').addEventListener('submit', loadReport);
document.querySelector('#load-deliveries-button').addEventListener('click', loadDeliveries);
document.querySelector('#delivery-list').addEventListener('submit', updateDelivery);
document.querySelector('#report-date').value = new Date().toISOString().slice(0, 10);
