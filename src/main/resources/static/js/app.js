(() => {
    'use strict';

    const API = '/api/v1/products';

    // ---- DOM references --------------------------------------------------
    const $ = (id) => document.getElementById(id);
    const tableBody = $('productTableBody');
    const alertArea = $('alertArea');
    const form = $('productForm');
    const formError = $('formError');
    const productModal = new bootstrap.Modal($('productModal'));
    const deleteModal = new bootstrap.Modal($('deleteModal'));

    // Current view: which list the table is showing (used to refresh after edits)
    let currentView = { type: 'all' };
    let pendingDeleteId = null;

    const money = new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR' });

    // ---- Helpers ---------------------------------------------------------
    function escapeHtml(value) {
        return String(value)
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;')
            .replace(/"/g, '&quot;')
            .replace(/'/g, '&#39;');
    }

    function showAlert(message, type = 'success') {
        const div = document.createElement('div');
        div.className = `alert alert-${type} alert-dismissible fade show`;
        div.setAttribute('role', 'alert');
        div.innerHTML = `${escapeHtml(message)}<button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>`;
        alertArea.prepend(div);
        setTimeout(() => bootstrap.Alert.getOrCreateInstance(div).close(), 4000);
    }

    async function request(url, options) {
        const response = await fetch(url, options);
        if (response.status === 204) return null;
        let body = null;
        try { body = await response.json(); } catch (e) { /* no body */ }
        if (!response.ok) {
            const err = new Error((body && body.message) || `Request failed (${response.status})`);
            err.fieldErrors = body && body.fieldErrors;
            throw err;
        }
        return body;
    }

    // ---- Rendering -------------------------------------------------------
    function stockBadge(p) {
        if (p.quantity === 0) return '<span class="badge text-bg-danger badge-stock">Out of stock</span>';
        if (p.lowStock) return '<span class="badge text-bg-warning badge-stock">⚠ Low stock</span>';
        return '<span class="badge text-bg-success badge-stock">In stock</span>';
    }

    function renderTable(products) {
        if (!products.length) {
            tableBody.innerHTML = '<tr><td colspan="7" class="text-center text-muted py-4">No products found.</td></tr>';
        } else {
            tableBody.innerHTML = products.map((p) => {
                const rowClass = p.quantity === 0 ? 'row-out-of-stock' : (p.lowStock ? 'row-low-stock' : '');
                return `
                <tr class="${rowClass}">
                    <td>${p.productId}</td>
                    <td>${escapeHtml(p.productName)}</td>
                    <td>${escapeHtml(p.category)}</td>
                    <td class="text-end">${money.format(p.price)}</td>
                    <td class="text-end">${p.quantity}</td>
                    <td>${stockBadge(p)}</td>
                    <td class="text-end text-nowrap">
                        <button class="btn btn-sm btn-outline-primary" data-action="edit" data-id="${p.productId}">Edit</button>
                        <button class="btn btn-sm btn-outline-danger" data-action="delete" data-id="${p.productId}">Delete</button>
                    </td>
                </tr>`;
            }).join('');
        }

        const lowCount = products.filter((p) => p.lowStock).length;
        $('countBadge').textContent = `${products.length} item${products.length === 1 ? '' : 's'}`;
        const lowBadge = $('lowCountBadge');
        lowBadge.classList.toggle('d-none', lowCount === 0);
        lowBadge.textContent = `${lowCount} low stock`;
    }

    // ---- Data loading ----------------------------------------------------
    async function loadCurrentView() {
        try {
            let url = API;
            let label = 'All products';
            switch (currentView.type) {
                case 'price': {
                    const params = new URLSearchParams({ minPrice: currentView.value });
                    url = `${API}/reports/price?${params}`;
                    label = `Price ≥ ${money.format(currentView.value)}`;
                    break;
                }
                case 'category': {
                    const params = new URLSearchParams({ category: currentView.value });
                    url = `${API}/reports/category?${params}`;
                    label = `Category: ${currentView.value}`;
                    break;
                }
                case 'top': {
                    const params = new URLSearchParams({ limit: currentView.value });
                    url = `${API}/reports/top-stock?${params}`;
                    label = `Top ${currentView.value} by stock`;
                    break;
                }
                default: {
                    const params = new URLSearchParams({ sort: $('sortSelect').value });
                    url = `${API}?${params}`;
                }
            }
            const products = await request(url);
            $('viewLabel').textContent = label;
            renderTable(products);
        } catch (e) {
            tableBody.innerHTML = '<tr><td colspan="7" class="text-center text-danger py-4">Could not load products.</td></tr>';
            showAlert(e.message, 'danger');
        }
    }

    // ---- Reports ---------------------------------------------------------
    $('btnPriceReport').addEventListener('click', () => {
        const value = $('minPrice').value;
        if (value === '' || Number(value) < 0) {
            showAlert('Enter a Min Price of 0.00 or more.', 'warning');
            return;
        }
        currentView = { type: 'price', value };
        loadCurrentView();
    });

    $('btnCategoryReport').addEventListener('click', () => {
        const value = $('categoryFilter').value.trim();
        if (!value) {
            showAlert('Select a category to filter by.', 'warning');
            return;
        }
        currentView = { type: 'category', value };
        loadCurrentView();
    });

    $('btnTopStock').addEventListener('click', () => {
        const value = Number($('topLimit').value);
        if (!Number.isInteger(value) || value < 1 || value > 100) {
            showAlert('Limit must be a whole number between 1 and 100.', 'warning');
            return;
        }
        currentView = { type: 'top', value };
        loadCurrentView();
    });

    $('btnReset').addEventListener('click', () => {
        currentView = { type: 'all' };
        $('minPrice').value = '';
        $('categoryFilter').value = '';
        loadCurrentView();
    });

    $('sortSelect').addEventListener('change', () => {
        currentView = { type: 'all' };
        loadCurrentView();
    });

    // ---- Add / Edit ------------------------------------------------------
    function resetForm() {
        form.reset();
        form.classList.remove('was-validated');
        formError.classList.add('d-none');
        $('productId').value = '';
        $('productIdDisplay').value = 'Auto-generated';
    }

    // ---- Category dropdowns (fixed list from the server) ------------------
    async function loadCategories() {
        try {
            const categories = await request(`${API}/categories`);
            ['categoryFilter', 'category'].forEach((id) => {
                categories.forEach((c) => $(id).add(new Option(c, c)));
            });
        } catch (e) {
            showAlert('Could not load the category list.', 'danger');
        }
    }

    $('btnAdd').addEventListener('click', () => {
        resetForm();
        $('productModalLabel').textContent = 'Add Product';
        productModal.show();
    });

    tableBody.addEventListener('click', async (event) => {
        const button = event.target.closest('button[data-action]');
        if (!button) return;
        const id = button.dataset.id;

        if (button.dataset.action === 'edit') {
            try {
                const p = await request(`${API}/${id}`);
                resetForm();
                $('productModalLabel').textContent = `Edit Product #${p.productId}`;
                $('productId').value = p.productId;
                $('productName').value = p.productName;
                $('productIdDisplay').value = p.productId;
                if (![...$('category').options].some((o) => o.value === p.category)) {
                    $('category').add(new Option(p.category, p.category));
                }
                $('category').value = p.category;
                $('price').value = p.price;
                $('quantity').value = p.quantity;
                productModal.show();
            } catch (e) {
                showAlert(e.message, 'danger');
            }
        } else if (button.dataset.action === 'delete') {
            pendingDeleteId = id;
            $('deleteName').textContent = button.closest('tr').children[1].textContent;
            deleteModal.show();
        }
    });

    // Client-side rules mirror the server: price > 0.00, quantity >= 0 (integer)
    function applyNumberRules() {
        const price = Number($('price').value);
        const qty = Number($('quantity').value);
        $('price').setCustomValidity($('price').value !== '' && price > 0 ? '' : 'invalid');
        $('quantity').setCustomValidity($('quantity').value !== '' && Number.isInteger(qty) && qty >= 0 ? '' : 'invalid');
    }
    $('price').addEventListener('input', applyNumberRules);
    $('quantity').addEventListener('input', applyNumberRules);

    form.addEventListener('submit', async (event) => {
        event.preventDefault();
        formError.classList.add('d-none');

        applyNumberRules();
        const price = Number($('price').value);
        const qty = Number($('quantity').value);

        if (!form.checkValidity()) {
            form.classList.add('was-validated');
            return;
        }

        const id = $('productId').value;
        const payload = {
            productName: $('productName').value.trim(),
            category: $('category').value.trim(),
            price: price,
            quantity: qty
        };

        $('btnSave').disabled = true;
        try {
            await request(id ? `${API}/${id}` : API, {
                method: id ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });
            productModal.hide();
            showAlert(id ? 'Product updated.' : 'Product added.');
            loadCurrentView();
        } catch (e) {
            const details = e.fieldErrors ? Object.values(e.fieldErrors).join(' • ') : e.message;
            formError.textContent = details;
            formError.classList.remove('d-none');
        } finally {
            $('btnSave').disabled = false;
        }
    });

    // ---- Delete ----------------------------------------------------------
    $('btnConfirmDelete').addEventListener('click', async () => {
        if (!pendingDeleteId) return;
        try {
            await request(`${API}/${pendingDeleteId}`, { method: 'DELETE' });
            showAlert('Product deleted.');
            loadCurrentView();
        } catch (e) {
            showAlert(e.message, 'danger');
        } finally {
            pendingDeleteId = null;
            deleteModal.hide();
        }
    });

    // ---- Init ------------------------------------------------------------
    loadCategories();
    loadCurrentView();
})();
