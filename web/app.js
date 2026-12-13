/**
 * NutriTrack - Web Client Application (Member 1 Food Module)
 */

document.addEventListener('DOMContentLoaded', () => {
    // Use the Java server when this page is opened through Live Server or
    // directly from disk. When served by NutriTrackServer, keep same-origin.
    const API_BASE = ['8080', '8081'].includes(window.location.port) ? '' : 'http://localhost:8081';

    // State variables for searching and sorting
    let currentSearch = '';
    let currentSort = 'NAME';
    let isAscending = true;

    // DOM Elements
    const foodTableBody = document.getElementById('foodTableBody');
    const foodCount = document.getElementById('foodCount');
    const foodSearch = document.getElementById('foodSearch');
    const foodSort = document.getElementById('foodSort');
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

    // Suggest saved foods and fill their profile on an exact name match.
    let foodLookupTimeout;
    foodNameInput.addEventListener('input', () => {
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
        submitFoodButton.disabled = false;
        foodNameHint.textContent = '';
        onlineSearchStatus.textContent = '';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        setTimeout(() => {
            document.getElementById('defaultServingSize').value = '100';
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
                if (['planner', 'reports'].includes(targetTab)) {
                    const frame = activeSection.querySelector('iframe');
                    if (frame) frame.contentWindow.location.reload();
                }
            }
        });
    });

    window.addEventListener('message', (event) => {
        if (event.origin !== window.location.origin || event.data?.type !== 'meal-saved') return;
        ['tab-dashboard', 'tab-history', 'tab-reports', 'tab-planner'].forEach(id => {
            const frame = document.querySelector(`#${id} iframe`);
            if (frame) frame.contentWindow.location.reload();
        });
    });

    // --- Load Food Catalog from Java API ---
    async function loadFoods() {
        try {
            const url = `${API_BASE}/api/foods?search=${encodeURIComponent(currentSearch)}&sortBy=${currentSort}&asc=${isAscending}`;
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
                    <td colspan="8" class="text-center text-muted" style="color: #ef4444 !important;">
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
        foodCount.textContent = foods.length;

        if (foods.length === 0) {
            foodTableBody.innerHTML = `
                <tr>
                    <td colspan="8" class="text-center text-muted">
                        No food items found matching your criteria. Add one on the left!
                    </td>
                </tr>
            `;
            return;
        }

        foods.forEach(food => {
            const row = document.createElement('tr');
            row.innerHTML = `
                <td><strong>#${food.foodId}</strong></td>
                <td><strong>${escapeHtml(food.foodName)}</strong></td>
                <td>${food.defaultServingSize} ${escapeHtml(food.servingUnit)}</td>
                <td><span class="badge-cal">${Number(food.calories).toFixed(1)} kcal</span></td>
                <td><span class="badge-pro">${Number(food.protein).toFixed(1)}g</span></td>
                <td><span class="badge-carb">${Number(food.carbohydrates).toFixed(1)}g</span></td>
                <td><span class="badge-fat">${Number(food.fats).toFixed(1)}g</span></td>
                <td>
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
    }

    // --- Add Food Form Handler ---
    addFoodForm.addEventListener('submit', async (e) => {
        e.preventDefault();

        const payload = {
            foodName: document.getElementById('foodName').value.trim(),
            servingUnit: document.getElementById('servingUnit').value,
            defaultServingSize: parseFloat(document.getElementById('defaultServingSize').value),
            calories: parseFloat(document.getElementById('calories').value),
            protein: parseFloat(document.getElementById('protein').value),
            carbohydrates: parseFloat(document.getElementById('carbohydrates').value),
            fats: parseFloat(document.getElementById('fats').value)
        };

        try {
            const response = await fetch(`${API_BASE}/api/foods`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                showToast(`Food '${payload.foodName}' added successfully!`, 'success');
                addFoodForm.reset();
                document.getElementById('defaultServingSize').value = '100';
                loadFoods();
            } else {
                showToast(result.message || 'Error adding food item.', 'error');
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

    btnToggleOrder.addEventListener('click', () => {
        isAscending = !isAscending;
        sortOrderIcon.textContent = isAscending ? '↑ Asc' : '↓ Desc';
        loadFoods();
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
    loadFoods();
});


