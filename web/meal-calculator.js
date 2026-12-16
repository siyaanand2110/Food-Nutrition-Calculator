(function () {
    'use strict';

    const $ = id => document.getElementById(id);
    const N = window.NutriNutrition;
    const fields = ['calories', 'protein', 'carbohydrates', 'fats', 'fiber', 'sugar', 'saturatedFat', 'sodium'];
    const totalFields = ['calories', 'protein', 'carbohydrates', 'fats'];
    const labels = { calories: 'Calories', protein: 'Protein', carbohydrates: 'Carbohydrates', fats: 'Fats',
        fiber: 'Fiber', sugar: 'Sugar', saturatedFat: 'Saturated Fat', sodium: 'Sodium' };
    let items = [];
    let searchSequence = 0;

    async function api(url, options) {
        const response = await fetch(url, Object.assign({ credentials: 'same-origin' }, options || {}));
        const data = await response.json().catch(() => ({}));
        if (!response.ok) throw new Error(data.error || data.message || `Request failed (${response.status})`);
        return data;
    }

    function status(message, kind = '') {
        const element = $('calcStatus');
        element.textContent = message;
        element.className = `calc-status${kind ? ` ${kind}` : ''}`;
    }

    function numeric(value) {
        return value == null || value === '' || !Number.isFinite(Number(value)) ? null : Number(value);
    }

    function nutrientsFrom(record) {
        return Object.fromEntries(fields.map(field => [field, numeric(record[field])]));
    }

    function safe(value) {
        const span = document.createElement('span');
        span.textContent = value == null ? '' : String(value);
        return span.innerHTML;
    }

    function format(value) {
        return value == null || !Number.isFinite(Number(value))
            ? 'Unavailable' : Number(value).toLocaleString(undefined, { maximumFractionDigits: 2 });
    }

    function profileFor(source, record) {
        if (source === 'Open Food Facts') {
            const per100g = nutrientsFrom(record);
            const per100ml = nutrientsFrom(record.nutrientsPer100ml || {});
            const hasMassValues = Object.values(per100g).some(value => value != null);
            const hasVolumeValues = Object.values(per100ml).some(value => value != null);
            return {
                foodId: null,
                foodName: record.name,
                brand: record.brand || '',
                source,
                referenceSize: 100,
                referenceUnit: 'grams',
                nutrients: hasMassValues ? per100g : per100ml,
                nutrientsPer100g: hasMassValues ? per100g : null,
                nutrientsPer100ml: hasVolumeValues ? per100ml : null,
                gramsPerMl: numeric(record.gramsPerMl),
                barcode: record.barcode || null
            };
        }
        if (source === 'USDA') {
            return {
                foodId: null,
                foodName: record.displayName || record.description,
                brand: record.brandName || record.brandOwner || '',
                source,
                referenceSize: numeric(record.servingSize) || 100,
                referenceUnit: N.normalizeUnit(record.servingUnit || 'grams'),
                nutrients: nutrientsFrom(record),
                referenceWeightGrams: numeric(record.referenceWeightGrams),
                referenceVolumeMl: numeric(record.referenceVolumeMl),
                gramsPerMl: numeric(record.gramsPerMl),
                gramsPerPiece: numeric(record.gramsPerPiece),
                barcode: record.barcodeNumber || null
            };
        }
        return {
            foodId: numeric(record.foodId),
            foodName: record.foodName,
            brand: record.brandName || '',
            source: 'NutriTrack',
            referenceSize: numeric(record.defaultServingSize) || 100,
            referenceUnit: N.normalizeUnit(record.servingUnit || 'grams'),
            nutrients: nutrientsFrom(record),
            barcode: record.barcodeNumber || null
        };
    }

    function unitLabel(unit) {
        return ({ grams: 'grams (g)', kg: 'kilograms (kg)', mg: 'milligrams (mg)', oz: 'ounces (oz)',
            lb: 'pounds (lb)', ml: 'milliliters (ml)', l: 'liters (l)', cup: 'cups',
            tablespoon: 'tablespoons', teaspoon: 'teaspoons', pieces: 'pieces', servings: 'servings' })[unit] || unit;
    }

    function showSearch(show) {
        $('foodSearchPanel').hidden = !show;
        if (show) $('foodQuery').focus();
    }

    async function searchFoods() {
        const query = $('foodQuery').value.trim();
        if (query.length < 2) {
            $('searchStatus').textContent = 'Enter at least two characters to search.';
            return;
        }

        const request = ++searchSequence;
        const resultsElement = $('foodMatches');
        resultsElement.replaceChildren();
        $('searchStatus').textContent = 'Searching the NutriTrack food database…';
        try {
            const records = await api(`/api/foods?search=${encodeURIComponent(query)}&sortBy=NAME&asc=true`);
            if (request !== searchSequence) return;
            if (!records.length) {
                $('searchStatus').textContent = 'No matching NutriTrack foods found. Add the food to the Food Catalog first.';
                return;
            }
            $('searchStatus').textContent = `${records.length} matching food record(s). Select the exact food.`;
            records.forEach(record => {
                const button = document.createElement('button');
                button.type = 'button';
                button.className = 'food-match';
                button.innerHTML = `<span><strong>${safe(record.foodName)}</strong><small>${safe([record.brandName, record.categoryName,
                    `${record.defaultServingSize} ${unitLabel(N.normalizeUnit(record.servingUnit || 'grams'))}`].filter(Boolean).join(' · '))}</small></span><span class="match-source">NutriTrack</span>`;
                button.addEventListener('click', () => selectCatalogRecord(record));
                resultsElement.append(button);
            });
        } catch (error) {
            $('searchStatus').textContent = `${error.message} Sign in if the catalog requires an account.`;
        }
    }

    function selectCatalogRecord(record) {
        try {
            selectProfile(profileFor('NutriTrack', record));
        } catch (error) {
            status(error.message, 'error');
        }
    }

    function selectProfile(profile) {
        if (!profile.foodName) throw new Error('The selected food record has no name.');
        const unit = N.normalizeUnit(profile.referenceUnit);
        const units = N.availableUnits(profile);
        if (!units.includes(unit)) units.unshift(unit);
        $('selectedFoodName').textContent = profile.foodName;
        $('selectedFoodInfo').textContent = [profile.brand, profile.source, profile.barcode ? `Barcode ${profile.barcode}` : '']
            .filter(Boolean).join(' · ');
        $('foodReference').textContent = `Source nutrition reference: ${profile.referenceSize} ${unit}. Unavailable nutrients stay blank.`;
        const select = $('foodUnit');
        select.replaceChildren(...[...new Set(units)].map(value => {
            const option = document.createElement('option');
            option.value = value;
            option.textContent = unitLabel(value);
            return option;
        }));
        select.value = unit;
        $('foodQuantity').value = profile.referenceSize;
        $('selectedFoodPanel').dataset.profile = JSON.stringify(profile);
        $('selectedFoodPanel').hidden = false;
        $('foodSearchPanel').hidden = true;
        status('Food loaded from its selected record. Set the serving and add it.');
    }

    function currentProfile() {
        try { return JSON.parse($('selectedFoodPanel').dataset.profile || 'null'); }
        catch (_) { return null; }
    }

    function addSelectedFood() {
        const profile = currentProfile();
        const quantity = numeric($('foodQuantity').value);
        const unit = $('foodUnit').value;
        if (!profile || quantity == null || quantity <= 0) {
            status('Enter a serving quantity greater than zero.', 'error');
            return;
        }
        const result = N.calculate(profile, quantity, unit);
        if (!result.ok) {
            status(result.reason, 'error');
            return;
        }
        items.push({ key: crypto.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}`,
            foodId: profile.foodId, foodName: profile.foodName, brand: profile.brand, source: profile.source,
            quantity, unit, profile, nutrition: result.values });
        $('selectedFoodPanel').hidden = true;
        $('selectedFoodPanel').dataset.profile = '';
        $('foodMatches').replaceChildren();
        $('foodQuery').value = '';
        $('searchStatus').textContent = 'Food added. Search for another food or calculate totals.';
        showSearch(true);
        renderItems();
        status('Food added. Nutrition totals updated.');
    }

    function recalculateItem(item) {
        const result = N.calculate(item.profile, item.quantity, item.unit);
        item.nutrition = result.ok ? result.values : Object.fromEntries(fields.map(field => [field, null]));
    }

    function renderItems() {
        const container = $('selectedFoods');
        container.replaceChildren();
        $('itemCount').textContent = `${items.length} item${items.length === 1 ? '' : 's'}`;
        if (!items.length) {
            container.innerHTML = '<div class="empty-state">No food items selected yet.</div>';
            renderTotals();
            return;
        }

        items.forEach(item => {
            const card = document.createElement('article');
            card.className = 'food-item';
            card.dataset.key = item.key;
            card.innerHTML = `<div class="item-top"><div><h3>${safe(item.foodName)}</h3><small class="muted">${safe([item.brand, item.source].filter(Boolean).join(' · '))}</small></div><button class="btn btn-quiet remove-item" type="button">Remove</button></div><div class="item-controls"><label>Serving quantity<input class="item-qty" type="number" min="0.001" step="any" value="${safe(item.quantity)}"></label><label>Serving unit<select class="item-unit">${N.availableUnits(item.profile).map(unit => `<option value="${safe(unit)}" ${unit === item.unit ? 'selected' : ''}>${safe(unitLabel(unit))}</option>`).join('')}</select></label></div><div class="item-nutrients">${fields.map(field => `<span>${labels[field]}: <b data-nutrient="${field}">${format(item.nutrition[field])}${field === 'calories' ? ' kcal' : field === 'sodium' ? ' mg' : ' g'}</b></span>`).join('')}</div>`;
            container.append(card);
            card.querySelector('.remove-item').addEventListener('click', () => {
                items = items.filter(candidate => candidate.key !== item.key);
                renderItems();
                status('Food removed. Nutrition totals updated.');
            });
            card.querySelector('.item-qty').addEventListener('input', event => {
                item.quantity = numeric(event.target.value);
                recalculateItem(item);
                updateCardNutrition(card, item);
                renderTotals();
                if (item.quantity == null || item.quantity <= 0) status('Serving quantity must be greater than zero.', 'error');
            });
            card.querySelector('.item-unit').addEventListener('change', event => {
                const requestedUnit = event.target.value;
                const converted = N.convertQuantity(item.profile, item.quantity, item.unit, requestedUnit);
                if (converted == null) {
                    event.target.value = item.unit;
                    status(`No reliable conversion from ${item.unit} to ${requestedUnit} is available.`, 'error');
                    return;
                }
                item.quantity = converted;
                item.unit = event.target.value;
                recalculateItem(item);
                renderItems();
                status('Serving unit updated. Nutrition totals recalculated.');
            });
        });
        renderTotals();
    }

    function updateCardNutrition(card, item) {
        fields.forEach(field => {
            const value = card.querySelector(`[data-nutrient="${field}"]`);
            if (value) value.textContent = `${format(item.nutrition[field])}${field === 'calories' ? ' kcal' : field === 'sodium' ? ' mg' : ' g'}`;
        });
    }

    function renderTotals() {
        const totals = N.sum(items.map(item => item.nutrition));
        totalFields.forEach(field => {
            const total = totals[field];
            const incomplete = total?.missing || 0;
            $(`total${field[0].toUpperCase()}${field.slice(1)}`).textContent = !items.length ? '—'
                : incomplete ? `${format(total.value)}*` : format(total?.value ?? 0);
        });
        const missingCount = totalFields.filter(field => items.some(item => item.nutrition[field] == null)).length;
        $('totalsCompleteness').textContent = !items.length ? 'Add foods to calculate combined nutrition.'
            : missingCount ? `* Partial totals: selected records are missing one or more of ${missingCount} nutrient(s); unavailable values are excluded.`
                : 'Totals use the nutrition values available in the selected records.';
    }

    function calculateNutrition() {
        if (!items.length) {
            status('Add at least one food item before calculating.', 'error');
            return;
        }
        const invalid = items.find(item => item.quantity == null || item.quantity <= 0);
        if (invalid) {
            status(`Enter a serving quantity greater than zero for ${invalid.foodName}.`, 'error');
            return;
        }
        items.forEach(recalculateItem);
        renderItems();
        status('Combined nutrition calculated from the selected food records.');
    }

    function clearAll() {
        searchSequence++;
        items = [];
        $('selectedFoodPanel').hidden = true;
        $('selectedFoodPanel').dataset.profile = '';
        $('foodMatches').replaceChildren();
        $('foodQuery').value = '';
        $('searchStatus').textContent = '';
        showSearch(false);
        renderItems();
        status('All selected foods and calculated totals have been cleared.');
    }

    $('showFoodSearch').addEventListener('click', () => showSearch($('foodSearchPanel').hidden));
    $('searchFoods').addEventListener('click', searchFoods);
    $('foodQuery').addEventListener('keydown', event => {
        if (event.key === 'Enter') { event.preventDefault(); searchFoods(); }
    });
    $('cancelFoodSelection').addEventListener('click', () => {
        $('selectedFoodPanel').hidden = true;
        $('selectedFoodPanel').dataset.profile = '';
        showSearch(true);
    });
    $('addSelectedFood').addEventListener('click', addSelectedFood);
    $('calculateNutrition').addEventListener('click', calculateNutrition);
    $('clearAll').addEventListener('click', clearAll);

    renderItems();
})();
