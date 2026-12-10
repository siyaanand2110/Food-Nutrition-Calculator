/**
 * NutriTrack - Web Client Application (Member 1 Food Module)
 */

document.addEventListener('DOMContentLoaded', () => {
    // Keep requests on the integrated API port, even when the page is served by
    // the standalone food server on 8080 or by a separate static server.
    const API_BASE = window.location.port === '8081' ? '' : 'http://localhost:8081';

    // State variables for searching and sorting
    let currentSearch = '';
    let currentSort = 'NAME';
    let isAscending = true;
    let currentCategory = '';
    let editingFoodId = null;
    let scannedFood = null;
    let loadedFoods = [];

    // DOM Elements
    const foodTableBody = document.getElementById('foodTableBody');
    const foodCount = document.getElementById('foodCount');
    const foodSearch = document.getElementById('foodSearch');
    const foodSort = document.getElementById('foodSort');
    const categoryFilter = document.getElementById('categoryFilter');
    const btnToggleOrder = document.getElementById('btnToggleOrder');
    const sortOrderIcon = document.getElementById('sortOrderIcon');
    const addFoodForm = document.getElementById('addFoodForm');
    const foodNameInput = document.getElementById('foodName');
    const foodNameSuggestions = document.getElementById('foodNameSuggestions');
    const foodNameHint = document.getElementById('foodNameHint');
    const submitFoodButton = document.getElementById('btnSubmitFood');
    const btnSearchOnline = document.getElementById('btnSearchOnline');
    const onlineSearchStatus = document.getElementById('onlineSearchStatus');
    const onlineResultsGroup = document.getElementById('onlineResultsGroup');
    const onlineFoodResults = document.getElementById('onlineFoodResults');
    const toast = document.getElementById('toast');
    const navButtons = document.querySelectorAll('.nav-btn');
    const tabContents = document.querySelectorAll('.tab-content');
    const foodCategory = document.getElementById('foodCategory');

    // Suggest saved foods and fill their profile on an exact name match.
    let foodLookupTimeout;
    foodNameInput.addEventListener('input', () => {
        if (editingFoodId !== null) return;
        onlineRequestId++;
        btnSearchOnline.disabled = false;
        onlineSearchStatus.textContent = '';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        clearTimeout(foodLookupTimeout);
        foodNameHint.textContent = '';
        submitFoodButton.disabled = false;
        document.getElementById('servingUnit').value = 'grams';
        document.getElementById('defaultServingSize').value = '100';
        ['calories', 'protein', 'carbohydrates', 'fats'].forEach(id => {
            document.getElementById(id).value = '';
        });
        const query = foodNameInput.value.trim();
        if (!query) {
            foodNameSuggestions.replaceChildren();
            return;
        }
        foodLookupTimeout = setTimeout(async () => {
            try {
                const response = await fetch(`${API_BASE}/api/foods?search=${encodeURIComponent(query)}&sortBy=NAME&asc=true`);
                if (!response.ok) return;
                const foods = await response.json();
                if (foodNameInput.value.trim().toLowerCase() !== query.toLowerCase()) return;
                foodNameSuggestions.replaceChildren(...foods.map(food => {
                    const option = document.createElement('option');
                    option.value = food.foodName;
                    return option;
                }));
                const exact = foods.find(food => food.foodName.toLowerCase() === query.toLowerCase());
                if (exact) {
                    document.getElementById('servingUnit').value = exact.servingUnit;
                    document.getElementById('defaultServingSize').value = exact.defaultServingSize;
                    document.getElementById('calories').value = exact.calories;
                    document.getElementById('protein').value = exact.protein;
                    document.getElementById('carbohydrates').value = exact.carbohydrates;
                    document.getElementById('fats').value = exact.fats;
                    submitFoodButton.disabled = true;
                    foodNameHint.textContent = 'Saved food selected. Its nutrition details are filled in.';
                }
            } catch (error) {
                console.error('Food lookup failed:', error);
            }
        }, 180);
    });
    addFoodForm.addEventListener('reset', () => {
        onlineRequestId++;
        editingFoodId = null;
        submitFoodButton.disabled = false;
        submitFoodButton.querySelector('span').textContent = '+ Add Food Item';
        foodNameHint.textContent = '';
        onlineSearchStatus.textContent = '';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        setTimeout(() => {
            document.getElementById('defaultServingSize').value = '100';
            document.getElementById('brandName').value = '';
            document.getElementById('barcodeNumber').value = '';
            foodCategory.value = 'Other';
        }, 0);
    });

    let onlineRequestId = 0;
    btnSearchOnline.addEventListener('click', async () => {
        const query = foodNameInput.value.trim();
        if (!query) {
            onlineSearchStatus.textContent = 'Enter a food name first.';
            foodNameInput.focus();
            return;
        }
        const requestId = ++onlineRequestId;
        btnSearchOnline.disabled = true;
        onlineSearchStatus.textContent = 'Searching USDA…';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        try {
            const response = await fetch(`${API_BASE}/api/foods/search-online`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ query })
            });
            const payload = await response.json();
            if (!response.ok) throw new Error(payload.error || 'USDA search failed.');
            if (requestId !== onlineRequestId) return;
            if (!payload.results?.length) {
                onlineSearchStatus.textContent = 'No USDA matches found. You can enter the nutrition manually.';
                return;
            }
            const placeholder = new Option('Choose a USDA match…', '');
            placeholder.disabled = true;
            placeholder.selected = true;
            onlineFoodResults.appendChild(placeholder);
            payload.results.forEach(food => {
                const option = document.createElement('option');
                option.value = food.fdcId;
                option.textContent = food.displayName;
                onlineFoodResults.appendChild(option);
            });
            onlineResultsGroup.hidden = false;
            onlineSearchStatus.textContent = `${payload.results.length} match(es). Choose one to load its nutrition.`;
        } catch (error) {
            if (requestId === onlineRequestId) {
                onlineSearchStatus.textContent = `${error.message} Manual entry is still available.`;
            }
        } finally {
            if (requestId === onlineRequestId) btnSearchOnline.disabled = false;
        }
    });

    onlineFoodResults.addEventListener('change', async () => {
        const fdcId = onlineFoodResults.value;
        if (!fdcId) return;
        const requestId = onlineRequestId;
        onlineSearchStatus.textContent = 'Loading USDA nutrition…';
        try {
            const response = await fetch(`${API_BASE}/api/foods/search-online?id=${encodeURIComponent(fdcId)}`);
            const food = await response.json();
            if (!response.ok) throw new Error(food.error || 'Could not load USDA food details.');
            if (requestId !== onlineRequestId || onlineFoodResults.value !== fdcId) return;

            foodNameInput.value = food.description;
            setServingUnit(food.servingUnit || 'grams');
            document.getElementById('defaultServingSize').value = food.servingSize ?? '';
            document.getElementById('calories').value = food.calories ?? '';
            document.getElementById('protein').value = food.protein ?? '';
            document.getElementById('carbohydrates').value = food.carbohydrates ?? '';
            document.getElementById('fats').value = food.fats ?? '';
            submitFoodButton.disabled = false;

            const missing = [
                ['calories', food.calories], ['protein', food.protein],
                ['carbohydrates', food.carbohydrates], ['fats', food.fats]
            ].filter(([, value]) => value == null).map(([name]) => name);
            const basis = `${food.servingSize} ${food.servingUnit}`;
            foodNameHint.textContent = `USDA FoodData Central • values per ${basis}${missing.length ? ` • Missing: ${missing.join(', ')} (enter manually)` : ''}`;
            onlineSearchStatus.textContent = 'Review or edit the values, then click Add Food.';

            // Keep duplicate-name protection for foods already saved locally.
            try {
                const localResponse = await fetch(`${API_BASE}/api/foods?search=${encodeURIComponent(food.description)}&sortBy=NAME&asc=true`);
                if (localResponse.ok && requestId === onlineRequestId) {
                    const localFoods = await localResponse.json();
                    const exists = localFoods.some(item => item.foodName.toLowerCase() === food.description.toLowerCase());
                    if (exists) {
                        submitFoodButton.disabled = true;
                        onlineSearchStatus.textContent = 'This food is already saved in your catalog.';
                    }
                }
            } catch (ignored) { /* Online nutrition remains usable if the local check fails. */ }
        } catch (error) {
            if (requestId === onlineRequestId) {
                onlineSearchStatus.textContent = `${error.message} Manual entry is still available.`;
            }
        }
    });

    function setServingUnit(unit) {
        const select = document.getElementById('servingUnit');
        if (![...select.options].some(option => option.value === unit)) {
            select.add(new Option(unit, unit));
        }
        select.value = unit;
    }

    // --- Tab Navigation ---
    navButtons.forEach(btn => {
        btn.addEventListener('click', () => {
            const targetTab = btn.getAttribute('data-tab');
            navButtons.forEach(b => b.classList.remove('active'));
            tabContents.forEach(tab => tab.classList.remove('active'));

            btn.classList.add('active');
            const activeSection = document.getElementById(`tab-${targetTab}`);
            if (activeSection) {
                activeSection.classList.add('active');
            }
        });
    });

    window.addEventListener('message', (event) => {
        if (event.origin !== window.location.origin || event.data?.type !== 'meal-saved') return;
        ['tab-dashboard', 'tab-history'].forEach(id => {
            const frame = document.querySelector(`#${id} iframe`);
            if (frame) frame.contentWindow.location.reload();
        });
    });

    // --- Load Food Catalog from Java API ---
    async function loadFoods() {
        try {
            const url = `${API_BASE}/api/foods?search=${encodeURIComponent(currentSearch)}&category=${encodeURIComponent(currentCategory)}&sortBy=${currentSort}&asc=${isAscending}`;
            const response = await fetch(url);
            
            if (!response.ok) {
                throw new Error(`Server returned HTTP ${response.status}`);
            }

            const foods = await response.json();
            renderFoodTable(foods);
        } catch (error) {
            console.error('Error fetching foods:', error);
            foodTableBody.innerHTML = `
                <tr>
                    <td colspan="12" class="text-center text-muted" style="color: #ef4444 !important;">
                        ⚠️ Could not connect to Java API. Ensure NutriTrackServer is running in VS Code.
                    </td>
                </tr>
            `;
            foodCount.textContent = '0';
        }
    }

    // --- Render Foods Table ---
    function renderFoodTable(foods) {
        foodTableBody.innerHTML = '';
        loadedFoods = foods;
        foodCount.textContent = foods.length;

        if (foods.length === 0) {
            foodTableBody.innerHTML = `
                <tr>
                    <td colspan="12" class="text-center text-muted">
                        No food items found matching your criteria. Add one on the left!
                    </td>
                </tr>
            `;
            return;
        }

        foods.forEach(food => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td><input type="checkbox" class="food-compare" data-id="${food.foodId}" aria-label="Compare ${escapeHtml(food.foodName)}"></td>
                <td><strong>#${food.foodId}</strong></td>
                <td><strong>${escapeHtml(food.foodName)}</strong></td>
                <td>${escapeHtml(food.brandName || '—')}</td>
                <td>${escapeHtml(food.categoryName || 'Other')}</td>
                <td>${food.defaultServingSize} ${escapeHtml(food.servingUnit)}</td>
                <td>${escapeHtml(food.barcodeNumber || '—')}</td>
                <td><span class="badge-cal">${Number(food.calories).toFixed(1)} kcal</span></td>
                <td><span class="badge-pro">${Number(food.protein).toFixed(1)}g</span></td>
                <td><span class="badge-carb">${Number(food.carbohydrates).toFixed(1)}g</span></td>
                <td><span class="badge-fat">${Number(food.fats).toFixed(1)}g</span></td>
                <td>
                    <button class="btn-edit-sm btn-edit" data-id="${food.foodId}" type="button">Edit</button>
                    <button class="btn-danger-sm btn-delete" data-id="${food.foodId}" data-name="${escapeHtml(food.foodName)}">
                        Delete
                    </button>
                </td>
            `;
            foodTableBody.appendChild(row);
        });

        // Attach delete listeners
        document.querySelectorAll('.btn-delete').forEach(btn => {
            btn.addEventListener('click', (e) => {
                const id = btn.getAttribute('data-id');
                const name = btn.getAttribute('data-name');
                confirmDeleteFood(id, name);
            });
        });
        document.querySelectorAll('.btn-edit').forEach(btn => {
            btn.addEventListener('click', () => {
                const food = loadedFoods.find(item => item.foodId === Number(btn.dataset.id));
                if (food) populateFoodForm(food);
            });
        });
    }

    function populateFoodForm(food) {
        editingFoodId = food.foodId;
        document.getElementById('foodName').value = food.foodName;
        document.getElementById('brandName').value = food.brandName || '';
        setServingUnit(food.servingUnit || 'grams');
        document.getElementById('defaultServingSize').value = food.defaultServingSize;
        document.getElementById('calories').value = food.calories;
        document.getElementById('protein').value = food.protein;
        document.getElementById('carbohydrates').value = food.carbohydrates;
        document.getElementById('fats').value = food.fats;
        document.getElementById('barcodeNumber').value = food.barcodeNumber || '';
        if (![...foodCategory.options].some(option => option.value === food.categoryName)) {
            foodCategory.add(new Option(food.categoryName, food.categoryName));
        }
        foodCategory.value = food.categoryName || 'Other';
        submitFoodButton.querySelector('span').textContent = 'Save Food Changes';
        foodNameHint.textContent = `Editing food #${food.foodId}.`;
        document.querySelector('#addFoodForm').scrollIntoView({ behavior: 'smooth', block: 'center' });
    }

    // --- Add Food Form Handler ---
    addFoodForm.addEventListener('submit', async (e) => {
        e.preventDefault();

        const payload = {
            foodId: editingFoodId,
            foodName: document.getElementById('foodName').value.trim(),
            brandName: document.getElementById('brandName').value.trim(),
            categoryName: foodCategory.value,
            barcodeNumber: document.getElementById('barcodeNumber').value.trim(),
            servingUnit: document.getElementById('servingUnit').value,
            defaultServingSize: parseFloat(document.getElementById('defaultServingSize').value),
            calories: parseFloat(document.getElementById('calories').value),
            protein: parseFloat(document.getElementById('protein').value),
            carbohydrates: parseFloat(document.getElementById('carbohydrates').value),
            fats: parseFloat(document.getElementById('fats').value)
        };

        try {
            const response = await fetch(`${API_BASE}/api/foods`, {
                method: editingFoodId ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                showToast(`Food '${payload.foodName}' ${editingFoodId ? 'updated' : 'added'} successfully!`, 'success');
                addFoodForm.reset();
                document.getElementById('defaultServingSize').value = '100';
                loadFoods();
                loadScannedProducts();
            } else {
                showToast(result.message || result.error || 'Error saving food item.', 'error');
            }
        } catch (error) {
            console.error('Submission error:', error);
            showToast('Failed to connect to Java server.', 'error');
        }
    });

    // --- Delete Food Handler ---
    async function confirmDeleteFood(foodId, foodName) {
        if (!confirm(`Are you sure you want to delete '${foodName}'?`)) {
            return;
        }

        try {
            const response = await fetch(`${API_BASE}/api/foods?id=${foodId}`, {
                method: 'DELETE'
            });

            const result = await response.json();

            if (response.ok && result.success) {
                showToast(`'${foodName}' was deleted.`, 'success');
                loadFoods();
                loadScannedProducts();
            } else {
                showToast(result.message || 'Cannot delete food item.', 'error');
            }
        } catch (error) {
            console.error('Delete error:', error);
            showToast('Error communicating with server.', 'error');
        }
    }

    // --- Search & Sort Event Listeners ---
    let searchDebounceTimeout;
    foodSearch.addEventListener('input', (e) => {
        clearTimeout(searchDebounceTimeout);
        searchDebounceTimeout = setTimeout(() => {
            currentSearch = e.target.value.trim();
            loadFoods();
        }, 200);
    });

    foodSort.addEventListener('change', (e) => {
        currentSort = e.target.value;
        loadFoods();
    });

    categoryFilter.addEventListener('change', (e) => {
        currentCategory = e.target.value;
        loadFoods();
    });

    btnToggleOrder.addEventListener('click', () => {
        isAscending = !isAscending;
        sortOrderIcon.textContent = isAscending ? '↑ Asc' : '↓ Desc';
        loadFoods();
    });

    async function loadFoodCategories() {
        try {
            const response = await fetch(`${API_BASE}/api/foods/categories`);
            if (!response.ok) throw new Error(`Could not load categories (HTTP ${response.status}).`);
            const categories = await response.json();
            const selectedCategory = foodCategory.value || 'Other';
            foodCategory.replaceChildren(...categories.map(name => new Option(name, name)));
            if (![...foodCategory.options].some(option => option.value === selectedCategory)) {
                foodCategory.add(new Option(selectedCategory, selectedCategory));
            }
            foodCategory.value = selectedCategory;
            const currentFilter = categoryFilter.value;
            categoryFilter.replaceChildren(new Option('All categories', ''));
            categories.forEach(name => categoryFilter.add(new Option(name, name)));
            categoryFilter.value = categories.includes(currentFilter) ? currentFilter : '';
        } catch (error) {
            document.getElementById('categoryStatus').textContent = error.message;
        }
    }

    document.getElementById('addCategoryForm').addEventListener('submit', async event => {
        event.preventDefault();
        const categoryName = document.getElementById('newCategoryName').value.trim();
        try {
            const response = await fetch(`${API_BASE}/api/foods/categories`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ categoryName })
            });
            const result = await response.json();
            if (!response.ok) throw new Error(result.message || result.error || 'Could not add category.');
            document.getElementById('newCategoryName').value = '';
            document.getElementById('categoryStatus').textContent = 'Category added.';
            await loadFoodCategories();
        } catch (error) {
            document.getElementById('categoryStatus').textContent = error.message;
        }
    });

    document.getElementById('barcodeLookupForm').addEventListener('submit', async event => {
        event.preventDefault();
        const barcode = document.getElementById('barcodeLookup').value.trim();
        const resultElement = document.getElementById('barcodeResult');
        const saveButton = document.getElementById('saveScannedProduct');
        const addButton = document.getElementById('addMissingBarcodeFood');
        scannedFood = null;
        saveButton.hidden = true;
        addButton.hidden = true;
        resultElement.textContent = 'Looking up barcode…';
        try {
            const response = await fetch(`${API_BASE}/api/foods/barcode?number=${encodeURIComponent(barcode)}`);
            const result = await response.json();
            if (response.status === 404) {
                resultElement.textContent = 'No product with this barcode exists in the food database.';
                addButton.hidden = false;
                return;
            }
            if (!response.ok) throw new Error(result.error || 'Barcode lookup failed.');
            scannedFood = result;
            resultElement.innerHTML = `<strong>${escapeHtml(result.foodName)}</strong>`
                + ` · ${escapeHtml(result.brandName || 'Unbranded')}`
                + ` · ${escapeHtml(result.categoryName || 'Other')}`
                + ` · ${Number(result.calories).toFixed(1)} kcal per ${result.defaultServingSize} ${escapeHtml(result.servingUnit)}`
                + ` · P ${Number(result.protein).toFixed(1)}g / C ${Number(result.carbohydrates).toFixed(1)}g / F ${Number(result.fats).toFixed(1)}g`;
            saveButton.hidden = false;
        } catch (error) {
            resultElement.textContent = error.message;
        }
    });

    document.getElementById('addMissingBarcodeFood').addEventListener('click', () => {
        const barcode = document.getElementById('barcodeLookup').value.trim();
        addFoodForm.reset();
        setTimeout(() => {
            document.getElementById('barcodeNumber').value = barcode;
        }, 0);
        document.getElementById('foodName').focus();
        showToast('Enter the product details, then add it to the database.', 'success');
    });

    document.getElementById('saveScannedProduct').addEventListener('click', async () => {
        if (!scannedFood) return;
        try {
            const response = await fetch(`${API_BASE}/api/foods/scanned`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ foodId: scannedFood.foodId })
            });
            const result = await response.json();
            if (!response.ok) throw new Error(result.message || result.error || 'Could not save product.');
            showToast('Product saved to your scanned products.', 'success');
            loadScannedProducts();
        } catch (error) {
            showToast(error.message, 'error');
        }
    });

    async function loadScannedProducts() {
        const body = document.getElementById('scannedProductsBody');
        try {
            const response = await fetch(`${API_BASE}/api/foods/scanned`);
            if (!response.ok) throw new Error(`Could not load saved products (HTTP ${response.status}).`);
            const foods = await response.json();
            body.replaceChildren();
            if (!foods.length) {
                body.innerHTML = '<tr><td colspan="5" class="text-center text-muted">No saved products yet.</td></tr>';
                return;
            }
            foods.forEach(food => {
                const row = document.createElement('tr');
                row.innerHTML = `<td>${escapeHtml(food.foodName)}</td>`
                    + `<td>${escapeHtml(food.brandName || '—')}</td>`
                    + `<td>${escapeHtml(food.barcodeNumber || '')}</td>`
                    + `<td>${food.defaultServingSize} ${escapeHtml(food.servingUnit)}</td>`
                    + `<td><button class="btn-danger-sm btn-remove-scan" data-id="${food.foodId}" type="button">Remove</button></td>`;
                body.appendChild(row);
            });
            body.querySelectorAll('.btn-remove-scan').forEach(button => {
                button.addEventListener('click', async () => {
                    try {
                        const response = await fetch(`${API_BASE}/api/foods/scanned?id=${button.dataset.id}`, { method: 'DELETE' });
                        const result = await response.json();
                        if (!response.ok) throw new Error(result.message || 'Could not remove saved product.');
                        loadScannedProducts();
                    } catch (error) {
                        showToast(error.message, 'error');
                    }
                });
            });
        } catch (error) {
            body.innerHTML = `<tr><td colspan="5" class="text-center text-muted">${escapeHtml(error.message)}</td></tr>`;
        }
    }

    document.getElementById('refreshScannedProducts').addEventListener('click', loadScannedProducts);

    document.getElementById('compareFoods').addEventListener('click', () => {
        const ids = [...document.querySelectorAll('.food-compare:checked')].map(input => Number(input.dataset.id));
        const selected = loadedFoods.filter(food => ids.includes(food.foodId));
        const target = document.getElementById('comparisonResults');
        if (selected.length < 2) {
            target.textContent = 'Select at least two foods in the catalog.';
            return;
        }
        const nutrients = [
            ['Calories (kcal)', 'calories'],
            ['Protein (g)', 'protein'],
            ['Carbohydrates (g)', 'carbohydrates'],
            ['Fat (g)', 'fats']
        ];
        let markup = '<div class="table-responsive"><table class="comparison-table"><thead><tr><th>Nutrient</th>';
        markup += selected.map(food => `<th>${escapeHtml(food.foodName)}<br><small>${food.defaultServingSize} ${escapeHtml(food.servingUnit)} per serving</small></th>`).join('');
        markup += '</tr></thead><tbody>';
        nutrients.forEach(([label, key]) => {
            const values = selected.map(food => Number(food[key]));
            const lowest = Math.min(...values);
            const highest = Math.max(...values);
            markup += `<tr><th>${label}</th>`;
            markup += values.map(value => {
                const highlight = highest !== lowest && value === highest ? 'higher'
                    : highest !== lowest && value === lowest ? 'lower' : '';
                return `<td class="${highlight}">${value.toFixed(1)}${key === 'calories' ? ' kcal' : ' g'}</td>`;
            }).join('');
            markup += '</tr>';
        });
        markup += '</tbody></table><p class="text-muted"><span class="higher">Green: highest</span> · <span class="lower">Blue: lowest</span></p></div>';
        target.innerHTML = markup;
    });

    // --- Toast Notifications ---
    function showToast(message, type = 'success') {
        toast.textContent = message;
        toast.className = `toast ${type}`;
        setTimeout(() => {
            toast.className = 'toast hidden';
        }, 3500);
    }

    function escapeHtml(text) {
        if (!text) return '';
        const map = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#039;' };
        return text.replace(/[&<>"']/g, m => map[m]);
    }

    // Initial Load on page startup
    loadFoodCategories();
    loadFoods();
    loadScannedProducts();
});
