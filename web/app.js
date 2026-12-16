/**
 * NutriTrack - Web Client Application (Member 1 Food Module)
 */

document.addEventListener('DOMContentLoaded', () => {
    // Keep requests on the integrated API port, even when the page is served by
    // the standalone food server on 8080 or by a separate static server.
    const API_BASE = window.location.protocol === 'file:' ? 'http://localhost:8081' : '';

    // State variables for searching and sorting
    let currentSearch = '';
    let currentSort = 'NAME';
    let isAscending = true;
    let currentCategory = '';
    let editingFoodId = null;
    let scannedFood = null;
    let loadedFoods = [];
    let onlineSearchMatches = new Map();
    let usdaSearchResults = [];
    let allUSDASearchResults = [];
    let usdaBrandMode = false;
    let brandedProducts = [];
    let allBrandedProducts = [];
    let nutritionBase = null;
    let productSearchQuery = '';
    let selectedFoodName = '';
    let categoryWasManuallyChosen = false;
    let selectedNutritionSource = 'UNKNOWN';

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
    const onlineMatchList = document.getElementById('onlineMatchList');
    const toast = document.getElementById('toast');
    const navButtons = document.querySelectorAll('.nav-btn[data-tab]');
    const tabContents = document.querySelectorAll('.tab-content');
    const foodCategory = document.getElementById('foodCategory');
    const brandSelect = document.getElementById('brandName');
    const customBrandInput = document.getElementById('customBrandName');
    const productVariantSelect = document.getElementById('productVariant');
    const productVariantGroup = document.getElementById('productVariantGroup');
    const btnSearchUsdaFallback = document.getElementById('btnSearchUsdaFallback');

    const nutrientFields = ['calories', 'protein', 'carbohydrates', 'fats', 'fiber', 'sugar', 'saturatedFat', 'sodium'];
    const defaultFoodCategories = ['Fruits', 'Vegetables', 'Dairy', 'Grains', 'Cereals', 'Pulses and Legumes', 'Meat', 'Seafood', 'Eggs', 'Bakery', 'Beverages', 'Snacks', 'Sweets and Desserts', 'Spices and Condiments', 'Other'];

    const CUSTOM_BRANDS_KEY = 'nutritrack.customBrands.v1';
    function savedCustomBrands() {
        try {
            const value = JSON.parse(localStorage.getItem(CUSTOM_BRANDS_KEY) || '[]');
            return Array.isArray(value) ? value.filter(name => typeof name === 'string' && name.trim()) : [];
        } catch (error) { return []; }
    }
    function addCustomBrandOption(name) {
        const clean = String(name || '').trim();
        if (!clean || [...brandSelect.options].some(option => option.value.toLowerCase() === clean.toLowerCase())) return;
        const customOption = [...brandSelect.options].find(option => option.value === '__custom__');
        brandSelect.insertBefore(new Option(clean, clean), customOption || null);
    }
    savedCustomBrands().forEach(addCustomBrandOption);
    customBrandInput.hidden = brandSelect.value !== '__custom__';
    brandSelect.addEventListener('change', () => {
        customBrandInput.hidden = brandSelect.value !== '__custom__';
        customBrandInput.required = brandSelect.value === '__custom__';
        if (brandSelect.value !== '__custom__') customBrandInput.value = '';
        updateManualFormValidity();
    });
    submitFoodButton.disabled = true;
    const servingSizeInput = document.getElementById('defaultServingSize');
    const servingQuantityInput = document.getElementById('servingQuantity');
    const servingUnitSelect = document.getElementById('servingUnit');
    let previousServingUnit = servingUnitSelect.value || 'grams';
    function effectiveServingAmount() {
        return Number(servingSizeInput.value) * Number(servingQuantityInput.value || 1);
    }
    function recalculateNutrition() {
        if (!nutritionBase || !window.NutriNutrition) return false;
        const result = window.NutriNutrition.calculate(nutritionBase, effectiveServingAmount(), servingUnitSelect.value);
        if (!result.ok) {
            foodNameHint.textContent = result.reason;
            nutrientFields.forEach(id => {
                const field = document.getElementById(id);
                field.value = '';
                field.placeholder = result.reason;
            });
            submitFoodButton.disabled = true;
            return false;
        }
        nutrientFields.forEach(id => {
            const value = result.values[id];
            const field = document.getElementById(id);
            field.value = value == null ? '' : String(value);
            field.placeholder = value == null ? 'Unavailable' : '';
        });
        foodNameHint.textContent = `${nutritionBase.hint || 'Nutrition source values'} Current amount: ${effectiveServingAmount()} ${servingUnitSelect.value}.`;
        const missingCore = ['calories', 'protein', 'carbohydrates', 'fats']
            .some(id => result.values[id] == null);
        submitFoodButton.disabled = missingCore;
        return true;
    }
    servingSizeInput.addEventListener('input', () => {
        recalculateNutrition();
    });
    servingQuantityInput.addEventListener('input', () => {
        recalculateNutrition();
        updateManualFormValidity();
    });
    document.getElementById('foodName').addEventListener('input', updateManualFormValidity);
    customBrandInput.addEventListener('input', updateManualFormValidity);
    nutrientFields.forEach(id => document.getElementById(id).addEventListener('input', () => {
        const field = document.getElementById(id);
        if (nutritionBase) {
            const value = field.value.trim() === '' ? null : Number(field.value);
            const baseAmount = Number(nutritionBase.referenceSize);
            const currentAmount = window.NutriNutrition?.convertQuantity(
                nutritionBase, effectiveServingAmount(), servingUnitSelect.value, nutritionBase.referenceUnit);
            if (currentAmount > 0 && baseAmount > 0 && (value == null || Number.isFinite(value))) {
                nutritionBase.nutrients[id] = value == null ? null : value * baseAmount / currentAmount;
            }
            const coreValid = ['calories', 'protein', 'carbohydrates', 'fats'].every(fieldId =>
                document.getElementById(fieldId).value.trim() !== '');
            submitFoodButton.disabled = !coreValid;
        } else if (selectedNutritionSource === 'UNKNOWN') {
            selectedNutritionSource = 'MANUAL_ENTRY';
        }
        updateManualFormValidity();
    }));
    servingSizeInput.addEventListener('input', updateManualFormValidity);

    function updateManualFormValidity() {
        const coreValid = ['calories', 'protein', 'carbohydrates', 'fats'].every(id => {
            const value = document.getElementById(id).value.trim();
            return value !== '' && Number.isFinite(Number(value)) && Number(value) >= 0;
        });
        const size = Number(servingSizeInput.value);
        const quantity = Number(servingQuantityInput.value);
        const valid = Boolean(foodNameInput.value.trim() && size > 0 && quantity > 0 && coreValid
                && (brandSelect.value !== '__custom__' || customBrandInput.value.trim()));
        if (!nutritionBase && valid) {
            const values = Object.fromEntries(nutrientFields.map(id => {
                const raw = document.getElementById(id).value.trim();
                return [id, raw === '' ? null : Number(raw)];
            }));
            setNutritionBaseline(values, size * quantity, servingUnitSelect.value, {
                hint: `Manual nutrition values per ${size * quantity} ${servingUnitSelect.value}.`
            });
            selectedNutritionSource = 'MANUAL_ENTRY';
            submitFoodButton.disabled = false;
            return;
        }
        if (!nutritionBase) submitFoodButton.disabled = !valid;
    }

    servingUnitSelect.addEventListener('focus', () => { previousServingUnit = servingUnitSelect.value; });
    servingUnitSelect.addEventListener('change', () => {
        if (!nutritionBase) { previousServingUnit = servingUnitSelect.value; return; }
        const converted = window.NutriNutrition?.convertQuantity(
            nutritionBase, effectiveServingAmount(), previousServingUnit, servingUnitSelect.value);
        if (converted == null) {
            const requested = servingUnitSelect.value;
            const requestedUnit = window.NutriNutrition.normalizeUnit(requested);
            const directVolumeProfile = ['ml', 'l', 'cup', 'tablespoon', 'teaspoon'].includes(requestedUnit)
                && nutritionBase.nutrientsPer100ml;
            if (directVolumeProfile) {
                previousServingUnit = servingUnitSelect.value;
                servingSizeInput.value = String(100 / Number(servingQuantityInput.value || 1));
                nutritionBase.hint = 'No reliable conversion from the previous unit; reset to the database reference of 100 ml.';
                recalculateNutrition();
                return;
            }
            servingUnitSelect.value = previousServingUnit;
            foodNameHint.textContent = `No reliable conversion from ${previousServingUnit} to ${requested} is available for this product.`;
            return;
        }
        servingSizeInput.value = Number((converted / Number(servingQuantityInput.value || 1)).toPrecision(8));
        previousServingUnit = servingUnitSelect.value;
        recalculateNutrition();
    });

    function setNutritionBaseline(values, size, unit = 'grams', metadata = {}) {
        const baseSize = Number(size);
        if (!Number.isFinite(baseSize) || baseSize <= 0) {
            nutritionBase = null;
            return;
        }
        nutritionBase = { referenceSize: baseSize, referenceUnit: unit, nutrients: {}, ...metadata };
        nutrientFields.forEach(id => {
            const value = values?.[id];
            nutritionBase.nutrients[id] = value == null || value === '' ? null : Number(value);
        });
        previousServingUnit = unit;
        const available = new Set(window.NutriNutrition?.availableUnits(nutritionBase) || []);
        [...servingUnitSelect.options].forEach(option => {
            option.disabled = !available.has(window.NutriNutrition.normalizeUnit(option.value));
        });
    }

    function resetProductChoices() {
        brandedProducts = [];
        allBrandedProducts = [];
        usdaSearchResults = [];
        allUSDASearchResults = [];
        usdaBrandMode = false;
        productVariantSelect.replaceChildren(new Option('Choose an exact product', ''));
        productVariantGroup.hidden = true;
        btnSearchUsdaFallback.hidden = true;
        document.getElementById('barcodeNumber').value = '';
        document.getElementById('internalBarcode').value = '';
        document.getElementById('internalBarcodePreviewGroup').hidden = true;
        document.getElementById('internalBarcodePreview').replaceChildren();
    }

    function assignInternalBarcode(existing = '') {
        const field = document.getElementById('internalBarcode');
        const value = existing || field.value || `NT-${crypto.randomUUID()}`;
        field.value = value;
        const group = document.getElementById('internalBarcodePreviewGroup');
        const status = document.getElementById('internalBarcodeStatus');
        group.hidden = false;
        try {
            if (!window.JsBarcode) throw new Error('Barcode renderer is unavailable.');
            window.JsBarcode('#internalBarcodePreview', value, {
                format: 'CODE128', displayValue: true, height: 54, margin: 8,
                lineColor: '#20133a', fontSize: 14
            });
            status.textContent = 'Internal NutriTrack code (not a manufacturer barcode).';
        } catch (error) {
            document.getElementById('internalBarcodePreview').replaceChildren();
            status.textContent = `${value} · ${error.message}`;
        }
        return value;
    }

    function showBrandOptions(products) {
        usdaBrandMode = false;
        productVariantGroup.hidden = false;
        btnSearchUsdaFallback.hidden = true;
        productVariantSelect.replaceChildren(new Option('Choose an exact product', ''));
        renderProductVariants('__all__');
    }

    function renderProductVariants(brand) {
        const products = brand === '__all__' ? brandedProducts : brand === '__unbranded__'
            ? brandedProducts.filter(product => !String(product.brand || '').trim())
            : brandedProducts.filter(product => String(product.brand || '').trim() === brand);
        productVariantSelect.replaceChildren(new Option('Choose an exact product', ''));
        products.forEach(product => {
            const option = new Option(productLabel(product), product.barcode);
            productVariantSelect.add(option);
        });
    }

    function renderUSDAResultsForBrand(brand) {
        const normalizedBrand = brand === '__unbranded__' ? '' : brand;
        let matches = normalizedBrand
            ? usdaSearchResults.filter(food => String(food.brandName || food.brandOwner || '').trim() === normalizedBrand)
            : usdaSearchResults;
        if (categoryWasManuallyChosen) matches = matches.filter(food => inferFoodCategory(food.description) === foodCategory.value);
        onlineFoodResults.replaceChildren(new Option('Choose a USDA match…', ''));
        matches.forEach(food => {
            onlineSearchMatches.set(String(food.fdcId), food);
            onlineFoodResults.add(new Option(food.displayName, food.fdcId));
        });
    }

    function setUSDAResultBrands(results) {
        usdaBrandMode = false;
        // Brand is user controlled; search-result metadata is shown in results
        // but never overwrites the form selection.
    }

    function productLabel(product) {
        return [product.name, product.brand, product.packageSize, product.barcode].filter(Boolean).join(' · ');
    }

    function renderMatchingProducts(usdaFoods, products) {
        onlineMatchList.replaceChildren();
        const entries = [
            ...usdaFoods.map(food => ({ kind: 'USDA', key: String(food.fdcId), title: food.displayName,
                brand: food.brandName || food.brandOwner || '', category: inferFoodCategory(food.description),
                source: 'USDA FoodData Central', serving: '' })),
            ...products.map(product => ({ kind: 'OFF', key: String(product.barcode), title: product.name,
                brand: product.brand || '', category: product.categoryName || inferFoodCategory(product.name),
                source: 'Open Food Facts', serving: product.packageSize || '' }))
        ];
        entries.forEach(entry => {
            const button = document.createElement('button');
            button.type = 'button';
            button.className = 'online-match-option';
            button.setAttribute('role', 'option');
            button.setAttribute('aria-selected', 'false');
            const radio = document.createElement('input');
            radio.type = 'radio';
            radio.name = 'matchingFoodProduct';
            radio.tabIndex = -1;
            radio.setAttribute('aria-hidden', 'true');
            const text = document.createElement('span');
            const title = document.createElement('span');
            title.className = 'online-match-title';
            title.textContent = entry.title || 'Unnamed food product';
            const meta = document.createElement('span');
            meta.className = 'online-match-meta';
            meta.textContent = [`Category: ${entry.category || 'Other'}`,
                entry.brand ? `Brand: ${entry.brand}` : 'Generic / Unbranded',
                entry.serving, `Source: ${entry.source}`].filter(Boolean).join(' · ');
            text.append(title, meta);
            button.append(radio, text);
            button.addEventListener('click', () => {
                onlineMatchList.querySelectorAll('.online-match-option').forEach(option => {
                    option.setAttribute('aria-selected', 'false');
                    option.querySelector('input').checked = false;
                });
                button.setAttribute('aria-selected', 'true');
                radio.checked = true;
                if (entry.kind === 'USDA') {
                    onlineFoodResults.value = entry.key;
                    onlineFoodResults.dispatchEvent(new Event('change'));
                    return;
                }
                const selected = products.find(product => String(product.barcode) === entry.key);
                if (!selected) return;
                const productKey = String(selected.name || '').trim().toLocaleLowerCase();
                brandedProducts = products.filter(product =>
                    String(product.name || '').trim().toLocaleLowerCase() === productKey);
                allBrandedProducts = products;
                showBrandOptions(brandedProducts);
                selectedFoodName = selected.name;
                onlineResultsGroup.hidden = true;
                onlineSearchStatus.textContent = 'Product match selected. Choose its brand and exact package variant.';
            });
            onlineMatchList.appendChild(button);
        });
    }

    foodCategory.addEventListener('change', () => {
        categoryWasManuallyChosen = true;
        onlineSearchStatus.textContent = nutritionBase || onlineFoodResults.value || productVariantSelect.value
            ? 'Category updated; the selected product and its barcode and nutrition were preserved.'
            : 'Category selected. Search when you are ready.';
    });

    productVariantSelect.addEventListener('change', async () => {
        const barcode = productVariantSelect.value;
        if (!barcode) return;
        const requestId = onlineRequestId;
        btnSearchOnline.disabled = true;
        clearSelectedProductProfile();
        document.getElementById('barcodeNumber').value = barcode;
        assignInternalBarcode();
        onlineSearchStatus.textContent = 'Loading product details and label nutrition…';
        try {
            const response = await fetch(`${API_BASE}/api/foods/products/details?barcode=${encodeURIComponent(barcode)}`);
            const product = await response.json();
            if (!response.ok) throw new Error(product.error || 'Could not load this product.');
            if (requestId !== onlineRequestId || productVariantSelect.value !== barcode) return;
            const missingCore = fillProductNutrition(product, 'Open Food Facts');
            let alreadySaved = false;
            const existingResponse = await fetch(`${API_BASE}/api/foods?barcode=${encodeURIComponent(barcode)}`);
            if (existingResponse.ok && requestId === onlineRequestId) {
                const existing = await existingResponse.json();
                if (existing.foodId) {
                    alreadySaved = true;
                    submitFoodButton.disabled = true;
                    onlineSearchStatus.textContent = 'This barcode is already in your catalog.';
                }
            }
            if (missingCore.length && !alreadySaved && requestId === onlineRequestId) {
                onlineSearchStatus.textContent = `This selected product is missing ${missingCore.join(', ')}. Its brand and barcode remain selected; choose another variant or use the generic fallback button if appropriate.`;
            }
        } catch (error) {
            if (requestId === onlineRequestId) {
                btnSearchUsdaFallback.hidden = false;
                onlineSearchStatus.textContent = `${error.message} Search for another product or use USDA generic foods.`;
            }
        } finally {
            if (requestId === onlineRequestId) btnSearchOnline.disabled = false;
        }
    });

    function fillProductNutrition(product, source) {
        // Product data supplies nutrition and serving only. Keep user-entered
        // food name, chosen brand and category intact.
        document.getElementById('barcodeNumber').value = product.barcode || '';
        document.getElementById('barcodeNumber').placeholder = product.barcode ? '' : 'Barcode Unavailable';
        assignInternalBarcode();
        selectedNutritionSource = source;
        setServingUnit('grams');
        document.getElementById('servingUnit').disabled = false;
        document.getElementById('defaultServingSize').value = '100';
        servingQuantityInput.value = '1';
        const nutrientValues = {
            calories: product.calories, protein: product.protein, carbohydrates: product.carbohydrates,
            fats: product.fats, fiber: product.fiber, sugar: product.sugar,
            saturatedFat: product.saturatedFat, sodium: product.sodium
        };
        nutrientFields.forEach(id => {
            const value = nutrientValues[id];
            const field = document.getElementById(id);
            field.value = value == null ? '' : value;
            field.placeholder = value == null ? 'Unavailable' : '';
        });
        setNutritionBaseline(nutrientValues, 100, 'grams', {
            nutrientsPer100g: nutrientValues,
            nutrientsPer100ml: product.nutrientsPer100ml || null,
            hint: `${source} label values per 100 g${product.packageSize ? ` · package ${product.packageSize}` : ''}.`
        });
        const missingCore = ['calories', 'protein', 'carbohydrates', 'fats']
            .filter(id => nutrientValues[id] == null);
        submitFoodButton.disabled = missingCore.length > 0;
        btnSearchUsdaFallback.hidden = missingCore.length === 0;
        foodNameHint.textContent = `${source} label values per 100 g${product.packageSize ? ` · package ${product.packageSize}` : ''}.`;
        onlineSearchStatus.textContent = missingCore.length
            ? `This product is missing ${missingCore.join(', ')} in its database record. Choose another product or use USDA generic foods.`
            : 'Product, barcode and available nutrition loaded from its database record.';
        return missingCore;
    }

    function setSelectedBrand(brand) {
        const clean = String(brand || '').trim();
        if (!clean) { brandSelect.value = 'Generic / No Brand'; customBrandInput.hidden = true; customBrandInput.required = false; return; }
        addCustomBrandOption(clean);
        brandSelect.value = clean;
        customBrandInput.hidden = true;
        customBrandInput.required = false;
    }

    function selectedBrandValue() {
        if (brandSelect.value === '__custom__') return customBrandInput.value.trim();
        return brandSelect.value === 'Generic / No Brand' ? '' : brandSelect.value.trim();
    }

    function clearSelectedProductProfile() {
        nutrientFields.forEach(id => {
            const field = document.getElementById(id);
            field.value = '';
            field.placeholder = 'Select a food product';
        });
        document.getElementById('defaultServingSize').value = '100';
        servingQuantityInput.value = '1';
        document.getElementById('servingUnit').value = 'grams';
        document.getElementById('servingUnit').disabled = false;
        document.getElementById('barcodeNumber').value = '';
        document.getElementById('barcodeNumber').placeholder = 'Barcode unavailable';
        document.getElementById('internalBarcode').value = '';
        document.getElementById('internalBarcodePreviewGroup').hidden = true;
        document.getElementById('internalBarcodePreview').replaceChildren();
        selectedNutritionSource = 'UNKNOWN';
        nutritionBase = null;
        btnSearchUsdaFallback.hidden = true;
        [...servingUnitSelect.options].forEach(option => { option.disabled = false; });
        submitFoodButton.disabled = true;
    }

    function nullableInputValue(id) {
        const value = document.getElementById(id).value.trim();
        return value === '' ? null : Number(value);
    }

    // Let the embedded feature pages fit their real content height so users
    // scroll the dashboard once instead of navigating nested frame scrollbars.
    document.querySelectorAll('.main-content iframe').forEach(frame => {
        frame.addEventListener('load', () => {
            const fit = () => {
                try {
                    const doc = frame.contentDocument;
                    if (!doc?.body) return;
                    frame.style.height = `${Math.max(doc.body.scrollHeight, doc.documentElement.scrollHeight)}px`;
                } catch (error) { console.warn('Could not size a NutriTrack module frame:', error); }
            };
            fit();
            [120, 500, 1400].forEach(delay => setTimeout(fit, delay));
            try {
                const doc = frame.contentDocument;
                if (doc?.body && window.ResizeObserver) {
                    const observer = new ResizeObserver(fit);
                    observer.observe(doc.body);
                    frame._nutriResizeObserver = observer;
                }
                frame.contentWindow.addEventListener('resize', fit);
            } catch (error) { /* Static frame content keeps its fallback height. */ }
        });
    });

    // Suggest saved foods and fill their profile on an exact name match.
    let foodLookupTimeout;
    let autoProductSearchTimeout;
    foodNameInput.addEventListener('input', () => {
        if (editingFoodId !== null) return;
        onlineRequestId++;
        btnSearchOnline.disabled = false;
        onlineSearchStatus.textContent = '';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        onlineMatchList.replaceChildren();
        clearTimeout(foodLookupTimeout);
        clearTimeout(autoProductSearchTimeout);
        foodNameHint.textContent = '';
        submitFoodButton.disabled = true;
        document.getElementById('servingUnit').value = 'grams';
        document.getElementById('servingUnit').disabled = false;
        document.getElementById('defaultServingSize').value = '100';
        nutrientFields.forEach(id => {
            const field = document.getElementById(id);
            field.value = '';
            field.placeholder = 'Select a food product';
        });
        nutritionBase = null;
        resetProductChoices();
        const query = foodNameInput.value.trim();
        if (!query) {
            foodNameSuggestions.replaceChildren();
            return;
        }
        foodLookupTimeout = setTimeout(async () => {
            try {
                const response = await fetch(`${API_BASE}/api/foods?search=${encodeURIComponent(query)}&sortBy=NAME&asc=true`);
                // A catalog lookup failure (for example, an unavailable local DB)
                // must not prevent searching the external product databases.
                if (!response.ok) {
                    scheduleProductSearch(query);
                    return;
                }
                const foods = await response.json();
                if (foodNameInput.value.trim().toLowerCase() !== query.toLowerCase()) return;
                foodNameSuggestions.replaceChildren(...foods.map(food => {
                    const option = document.createElement('option');
                    option.value = food.foodName;
                    return option;
                }));
                const exact = foods.find(food => food.foodName.toLowerCase() === query.toLowerCase());
                if (exact) {
                    document.getElementById('barcodeNumber').value = exact.barcodeNumber || '';
                    setServingUnit(exact.servingUnit);
                    document.getElementById('servingUnit').disabled = false;
                    document.getElementById('defaultServingSize').value = exact.defaultServingSize;
                    document.getElementById('calories').value = exact.calories;
                    document.getElementById('protein').value = exact.protein;
                    document.getElementById('carbohydrates').value = exact.carbohydrates;
                    document.getElementById('fats').value = exact.fats;
                    document.getElementById('fiber').value = exact.fiber ?? '';
                    document.getElementById('sugar').value = exact.sugar ?? '';
                    document.getElementById('saturatedFat').value = exact.saturatedFat ?? '';
                    document.getElementById('sodium').value = exact.sodium ?? '';
                    setNutritionBaseline({ calories: exact.calories, protein: exact.protein, carbohydrates: exact.carbohydrates,
                        fats: exact.fats, fiber: exact.fiber, sugar: exact.sugar,
                        saturatedFat: exact.saturatedFat, sodium: exact.sodium }, exact.defaultServingSize, exact.servingUnit);
                    assignInternalBarcode(exact.internalBarcode || '');
                    selectedNutritionSource = exact.nutritionSource || 'LOCAL_CATALOG';
                    submitFoodButton.disabled = true;
                    foodNameHint.textContent = 'Saved food selected. Its nutrition details are filled in.';
                    // Still offer actual branded matches for the typed food name;
                    // the local saved item is only a suggestion, not a search stop.
                    scheduleProductSearch(query);
                    return;
                }
                scheduleProductSearch(query);
            } catch (error) {
                console.error('Food lookup failed:', error);
                scheduleProductSearch(query);
            }
        }, 180);
    });

    function scheduleProductSearch(query) {
        clearTimeout(autoProductSearchTimeout);
        if (query.trim().length < 2) return;
        autoProductSearchTimeout = setTimeout(() => {
            if (foodNameInput.value.trim().toLowerCase() !== query.toLowerCase()
                    || editingFoodId !== null) return;
            btnSearchOnline.click();
        }, 350);
    }
    addFoodForm.addEventListener('reset', () => {
        onlineRequestId++;
        editingFoodId = null;
        submitFoodButton.disabled = true;
        submitFoodButton.querySelector('span').textContent = '+ Add Food Item';
        foodNameHint.textContent = '';
        onlineSearchStatus.textContent = '';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        setTimeout(() => {
            document.getElementById('servingUnit').disabled = false;
            document.getElementById('defaultServingSize').value = '100';
            servingQuantityInput.value = '1';
            resetProductChoices();
            document.getElementById('barcodeNumber').value = '';
            brandSelect.value = 'Generic / No Brand';
            customBrandInput.value = '';
            customBrandInput.hidden = true;
            customBrandInput.required = false;
            foodCategory.value = 'Other';
            categoryWasManuallyChosen = false;
            nutritionBase = null;
            selectedNutritionSource = 'UNKNOWN';
        }, 0);
    });

    let onlineRequestId = 0;
    let preferUSDAOnce = false;
    btnSearchUsdaFallback.addEventListener('click', () => {
        preferUSDAOnce = true;
        btnSearchOnline.click();
    });
    btnSearchOnline.addEventListener('click', async () => {
        clearTimeout(autoProductSearchTimeout);
        const query = preferUSDAOnce && productSearchQuery
            ? productSearchQuery : foodNameInput.value.trim();
        if (!query) {
            onlineSearchStatus.textContent = 'Enter a food name first.';
            foodNameInput.focus();
            return;
        }
        const requestId = ++onlineRequestId;
        productSearchQuery = query;
        selectedFoodName = '';
        const skipBrandedSearch = preferUSDAOnce;
        preferUSDAOnce = false;
        btnSearchOnline.disabled = true;
        onlineSearchStatus.textContent = 'Searching USDA and Open Food Facts…';
        onlineResultsGroup.hidden = true;
        onlineFoodResults.replaceChildren();
        onlineMatchList.replaceChildren();
        productVariantGroup.hidden = true;
        resetProductChoices();
        clearSelectedProductProfile();
        try {
            const requests = [
                fetch(`${API_BASE}/api/foods/search-online`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ query })
                }),
                skipBrandedSearch ? Promise.resolve(null) : fetch(`${API_BASE}/api/foods/products/search`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ query, category: categoryWasManuallyChosen ? foodCategory.value : '',
                        brand: selectedBrandValue() })
                })
            ];
            const [usdaRequest, brandedRequest] = await Promise.allSettled(requests);
            if (requestId !== onlineRequestId) return;
            let payload = { results: [] };
            let productPayload = { results: [] };
            let searchErrors = [];
            if (usdaRequest.status === 'fulfilled') {
                const response = usdaRequest.value;
                payload = await response.json();
                if (!response.ok) searchErrors.push(payload.error || 'USDA search failed.');
            } else searchErrors.push('USDA search failed.');
            if (brandedRequest.status === 'fulfilled' && brandedRequest.value) {
                const response = brandedRequest.value;
                productPayload = await response.json();
                if (!response.ok) searchErrors.push(productPayload.error || 'Product search failed.');
            } else if (brandedRequest.status === 'rejected') searchErrors.push('Product search failed.');
            if (requestId !== onlineRequestId) return;
            allUSDASearchResults = payload.results || [];
            // USDA search records do not expose a consistent category taxonomy;
            // keep relevant food matches instead of dropping them on a guessed category.
            usdaSearchResults = allUSDASearchResults;
            allBrandedProducts = productPayload.results || [];
            brandedProducts = allBrandedProducts;
            if (!usdaSearchResults.length && !brandedProducts.length) {
                onlineSearchStatus.textContent = searchErrors.length
                    ? `External food search failed: ${searchErrors.join(' ')}`
                    : 'Search completed, but no matching branded products or USDA foods were found.';
                return;
            }
            setUSDAResultBrands(usdaSearchResults);
            const placeholder = new Option('Choose a USDA match…', '');
            placeholder.disabled = true;
            placeholder.selected = true;
            onlineFoodResults.appendChild(placeholder);
            onlineSearchMatches = new Map();
            usdaSearchResults.forEach(food => {
                onlineSearchMatches.set(String(food.fdcId), food);
                const option = document.createElement('option');
                option.value = food.fdcId;
                option.textContent = food.displayName;
                onlineFoodResults.appendChild(option);
            });
            renderMatchingProducts(usdaSearchResults, brandedProducts);
            onlineResultsGroup.hidden = false;
            onlineSearchStatus.textContent = `${usdaSearchResults.length + brandedProducts.length} matching product/food result(s). Select the exact item.`;
        } catch (error) {
            if (requestId === onlineRequestId) {
                onlineSearchStatus.textContent = `${error.message} Try a different food search.`;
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

            const searchMatch = onlineSearchMatches.get(String(fdcId)) || {};
            selectedFoodName = food.description;
            const brand = food.brandName || food.brandOwner || searchMatch.brandName || searchMatch.brandOwner || '';
            const barcode = food.barcodeNumber || searchMatch.barcodeNumber || '';

            onlineSearchStatus.textContent = `Checking brands and products associated with ${food.description}…`;
            clearSelectedProductProfile();
            try {
                // Search with the user's original phrase (for example "noodles"),
                // not USDA's long generic label ("Noodles, cooked (Survey FNDDS)").
                // USDA labels often append preparation and survey metadata. Use
                // the selected record's food name, not the original broad query.
                const brandedQuery = food.description.replace(/\s*\([^)]*\)/g, '').trim() || food.description;
                const brandedResponse = await fetch(`${API_BASE}/api/foods/products/search`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ query: brandedQuery,
                        category: categoryWasManuallyChosen ? foodCategory.value : '',
                        brand: selectedBrandValue() })
                });
                const brandedPayload = await brandedResponse.json();
                if (requestId !== onlineRequestId || onlineFoodResults.value !== fdcId) return;
                if (brandedResponse.ok && brandedPayload.results?.length) {
                    allBrandedProducts = brandedPayload.results;
                    brandedProducts = brandedPayload.results;
                    showBrandOptions(brandedProducts);
                    onlineResultsGroup.hidden = true;
                    onlineSearchStatus.textContent = `${brandedProducts.length} product record(s) associated with this food. Select a brand, then an exact product.`;
                    return;
                }
            } catch (ignored) {
                // Use the USDA record only when branded lookup is unavailable.
            }

            productVariantGroup.hidden = true;
            document.getElementById('barcodeNumber').value = /^\d{8,14}$/.test(barcode) ? barcode : '';
            document.getElementById('barcodeNumber').placeholder = barcode ? '' : 'Barcode Unavailable';
            assignInternalBarcode();
            selectedNutritionSource = brand ? 'USDA_BRANDED' : 'USDA_GENERIC';
            const serving = normalizeServing(food.servingSize, food.servingUnit);
            setServingUnit(serving.unit);
            document.getElementById('servingUnit').disabled = false;
            document.getElementById('defaultServingSize').value = serving.size ?? '';
            const nutrientValues = {
                calories: food.calories, protein: food.protein, carbohydrates: food.carbohydrates,
                fats: food.fats, fiber: food.fiber, sugar: food.sugar,
                saturatedFat: food.saturatedFat, sodium: food.sodium
            };
            nutrientFields.forEach(id => {
                const value = nutrientValues[id];
                const field = document.getElementById(id);
                field.value = value == null ? '' : value;
                field.placeholder = value == null ? 'Unavailable' : '';
            });
            setNutritionBaseline(nutrientValues, serving.size, serving.unit, {
                referenceWeightGrams: food.referenceWeightGrams,
                gramsPerMl: food.gramsPerMl,
                gramsPerPiece: food.gramsPerPiece,
                hint: `USDA FoodData Central values per ${serving.size} ${serving.unit}.`
            });
            const missingCore = ['calories', 'protein', 'carbohydrates', 'fats']
                .filter(id => nutrientValues[id] == null);
            submitFoodButton.disabled = missingCore.length > 0;
            btnSearchUsdaFallback.hidden = missingCore.length === 0;
            const basis = `${serving.size} ${serving.unit}`;
            foodNameHint.textContent = `USDA FoodData Central values per ${basis}.`;
            onlineSearchStatus.textContent = missingCore.length
                ? `Generic USDA nutrition is missing ${missingCore.join(', ')}. Choose another USDA match.`
                : 'Generic USDA nutrition loaded. Brand and manufacturer barcode are not available for this record.';

            // Keep duplicate-name protection for foods already saved locally.
            try {
                const manualFoodName = foodNameInput.value.trim();
                const localResponse = await fetch(`${API_BASE}/api/foods?search=${encodeURIComponent(manualFoodName)}&sortBy=NAME&asc=true`);
                if (localResponse.ok && requestId === onlineRequestId) {
                    const localFoods = await localResponse.json();
                    const exists = localFoods.some(item => item.foodName.toLowerCase() === manualFoodName.toLowerCase());
                    if (exists) {
                        submitFoodButton.disabled = true;
                        onlineSearchStatus.textContent = 'This food is already saved in your catalog.';
                    }
                }
            } catch (ignored) { /* Online nutrition remains usable if the local check fails. */ }

        } catch (error) {
            if (requestId === onlineRequestId) {
                onlineSearchStatus.textContent = `${error.message} Try a different product or USDA generic search.`;
            }
        }
    });

    function setServingUnit(unit) {
        const select = document.getElementById('servingUnit');
        unit = normalizeServing(1, unit).unit;
        if (![...select.options].some(option => option.value === unit)) {
            select.add(new Option(unit, unit));
        }
        select.value = unit;
        previousServingUnit = unit;
    }

    function normalizeServing(size, unit) {
        const clean = String(unit || 'grams').trim().toLowerCase().replace(/\./g, '');
        if (['fl oz', 'floz', 'fluid ounce', 'fluid ounces', 'fluidounce', 'fluidounces'].includes(clean)) {
            return { size: size == null ? size : Number(size) * 29.5735295625, unit: 'ml' };
        }
        const aliases = { g: 'grams', gram: 'grams', grams: 'grams', kilogram: 'kg', kilograms: 'kg',
            milliliter: 'ml', milliliters: 'ml', millilitre: 'ml', millilitres: 'ml',
            liter: 'l', litre: 'l', liters: 'l', litres: 'l', piece: 'pieces', serving: 'servings' };
        return { size, unit: aliases[clean] || clean || 'grams' };
    }

    function inferFoodCategory(description) {
        const name = String(description || '').toLowerCase();
        const rules = [
            ['Fruits', /\b(apple|banana|orange|berry|berries|grape|mango|peach|pear|fruit)\b/],
            ['Vegetables', /\b(vegetable|spinach|broccoli|carrot|lettuce|tomato|potato|onion|pepper)\b/],
            ['Dairy', /\b(milk|cheese|yogurt|yoghurt|cream|butter)\b/],
            ['Grains', /\b(oat|oats|rice|bread|wheat|pasta|noodle|cereal|quinoa|grain)\b/],
            ['Protein Foods', /\b(chicken|beef|pork|turkey|fish|salmon|egg|tofu|lentil|bean|protein)\b/],
            ['Beverages', /\b(beverage|drink|juice|coffee|tea|water|soda)\b/],
            ['Snacks', /\b(chips|cracker|cookie|snack|popcorn|pretzel)\b/],
            ['Bakery', /\b(bakery|cake|pastry|muffin|croissant)\b/],
            ['Meat', /\b(meat|sausage|ham|bacon)\b/],
            ['Fast Food', /\b(pizza|burger|fries|fast food)\b/]
        ];
        return rules.find(([, pattern]) => pattern.test(name))?.[0] || 'Other';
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
                const sectionTitle = document.getElementById('currentSection');
                if (sectionTitle) sectionTitle.textContent = btn.textContent.trim();
                if (['planner', 'reports'].includes(targetTab)) {
                    const frame = activeSection.querySelector('iframe');
                    if (frame) frame.contentWindow.location.reload();
                }
                history.replaceState(null, '', `#tab-${targetTab}`);
            }
        });
    });

    const accountLabel = document.getElementById('accountLabel');
    const loginButton = document.getElementById('loginButton');
    const logoutButton = document.getElementById('logoutButton');
    fetch('/api/auth/session', { credentials: 'same-origin' }).then(async response => {
        if (!response.ok) throw new Error('Guest session');
        const result = await response.json();
        const user = result.user || result;
        if (accountLabel) accountLabel.textContent = user.fullName || user.email || 'Account';
        if (loginButton) loginButton.hidden = true;
        if (logoutButton) logoutButton.hidden = false;
    }).catch(() => {
        if (accountLabel) accountLabel.textContent = 'Guest';
        if (loginButton) loginButton.hidden = false;
        if (logoutButton) logoutButton.hidden = true;
    });

    const requestedTab = location.hash.match(/^#tab-([a-z-]+)$/)?.[1];
    if (requestedTab) document.querySelector(`.nav-btn[data-tab="${requestedTab}"]`)?.click();
    const profileDetails = document.getElementById('profileDetails');
    if (profileDetails) {
        fetch('/api/auth/session', { credentials: 'same-origin' }).then(async response => {
            if (!response.ok) { profileDetails.textContent = 'Sign in to view account details.'; return; }
            const result = await response.json();
            const user = result.user || result;
            profileDetails.replaceChildren();
            [["Name", user.fullName], ["Email", user.email], ["Account type", user.role]].forEach(([label, value]) => {
                const line = document.createElement('p');
                const strong = document.createElement('strong');
                strong.textContent = `${label}: `;
                line.append(strong, document.createTextNode(value || ''));
                profileDetails.appendChild(line);
            });
        }).catch(() => { profileDetails.textContent = 'Could not load account details.'; });
    }
    if (logoutButton) logoutButton.addEventListener('click', async () => {
        logoutButton.disabled = true;
        try { await fetch('/api/auth/logout', { method: 'POST', credentials: 'same-origin' }); }
        finally { location.replace('/login.html'); }
    });
    const bmiForm = document.getElementById('bmiForm');
    if (bmiForm) bmiForm.addEventListener('submit', async event => {
        event.preventDefault();
        const heightCm = Number(document.getElementById('bmiHeight').value);
        const weightKg = Number(document.getElementById('bmiWeight').value);
        const age = Number(document.getElementById('bmiAge').value);
        const result = document.getElementById('bmiResult');
        if (!Number.isFinite(heightCm) || heightCm < 80 || heightCm > 250
                || !Number.isFinite(weightKg) || weightKg < 20 || weightKg > 500
                || !Number.isInteger(age) || age < 1 || age > 120) {
            document.getElementById('bmiExplanation').textContent = 'Enter a height from 80 to 250 cm, a weight from 20 to 500 kg and an age from 1 to 120.';
            return;
        }
        document.getElementById('bmiExplanation').textContent = 'Calculating your result…';
        try {
            const query = new URLSearchParams({ height: String(heightCm), weight: String(weightKg), age: String(age) });
            const response = await fetch(`${API_BASE}/api/health/bmi?${query}`);
            const data = await response.json();
            if (!response.ok) throw new Error(data.error || 'BMI calculation failed.');
            const value = Number(data.bmi);
            const category = age < 20 ? 'Age-specific review' : value < 18.5 ? 'Underweight'
                : value < 25 ? 'Normal weight' : value < 30 ? 'Overweight' : 'Obesity';
            document.getElementById('bmiValue').textContent = value.toFixed(1);
            document.getElementById('bmiCategory').textContent = category;
            document.getElementById('bmiCategory').className = `bmi-category ${age < 20 ? 'is-neutral' : category.toLowerCase().replaceAll(' ', '-')}`;
            document.getElementById('bmiExplanation').textContent = `${data.explanation || ''} BMI is a screening measure, not a diagnosis.`;
            const range = document.getElementById('bmiRange');
            if (age < 20) range.textContent = 'Adult reference range is not used under age 20.';
            else {
                const metres = heightCm / 100;
                range.textContent = `${(18.5 * metres * metres).toFixed(1)}–${(24.9 * metres * metres).toFixed(1)} kg`;
            }
            const marker = document.getElementById('bmiMarker');
            marker.hidden = age < 20;
            marker.style.left = `${Math.max(0, Math.min(100, (value - 10) / 30 * 100))}%`;
        } catch (error) {
            document.getElementById('bmiExplanation').textContent = `${error.message} Check that the Java server is available.`;
        }
    });

    const weightHistoryForm = document.getElementById('weightHistoryForm');
    const weightHistoryRows = document.getElementById('weightHistoryRows');
    const weightHistoryStatus = document.getElementById('weightHistoryStatus');
    if (weightHistoryForm && weightHistoryRows && weightHistoryStatus) {
        const dateField = document.getElementById('weightEntryDate');
        const heightField = document.getElementById('heightEntry');
        const weightField = document.getElementById('weightEntry');
        const bmiPreview = document.getElementById('measurementBmiPreview');
        const localToday = new Date();
        localToday.setMinutes(localToday.getMinutes() - localToday.getTimezoneOffset());
        dateField.value = localToday.toISOString().slice(0, 10);
        const updateBmiPreview = () => {
            const weight = Number(weightField.value), height = Number(heightField.value);
            bmiPreview.textContent = weight > 0 && height >= 80 && height <= 250
                ? `Calculated BMI: ${(weight / ((height / 100) ** 2)).toFixed(2)}`
                : 'Enter weight and height to preview BMI.';
        };
        weightField.addEventListener('input', updateBmiPreview);
        heightField.addEventListener('input', updateBmiPreview);
        weightHistoryForm.addEventListener('submit', async event => {
            event.preventDefault();
            weightHistoryStatus.textContent = 'Saving measurement…';
            try {
                const response = await fetch(`${API_BASE}/api/health/weight-history`, {
                    method: 'POST', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({
                        weight: Number(weightField.value),
                        heightCm: Number(heightField.value),
                        date: dateField.value
                    })
                });
                const data = await response.json();
                if (!response.ok) throw new Error(data.error || 'Could not save the measurement.');
                weightHistoryStatus.textContent = `Measurement saved. BMI ${Number(data.bmi).toFixed(2)}.`;
                weightField.value = '';
                heightField.value = '';
                updateBmiPreview();
                await loadWeightHistory();
            } catch (error) {
                weightHistoryStatus.textContent = error.message;
            }
        });
        document.getElementById('bmiHistoryPeriod').addEventListener('change', loadBmiHistory);
        loadWeightHistory();
    }

    async function loadWeightHistory() {
        if (!weightHistoryRows) return;
        try {
            const response = await fetch(`${API_BASE}/api/health/weight-history`);
            const data = await response.json();
            if (response.status === 401) {
                weightHistoryRows.innerHTML = '<tr><td colspan="6">Sign in to view and save your private weight history.</td></tr>';
                weightHistoryStatus.replaceChildren(document.createTextNode('Weight tracking is available after you '));
                const signIn = document.createElement('a'); signIn.href = '/login.html'; signIn.textContent = 'sign in';
                weightHistoryStatus.append(signIn, document.createTextNode('.'));
                document.getElementById('weightChart').innerHTML = '<p class="empty-state">Sign in to view your saved weight chart.</p>';
                document.getElementById('currentWeightStat').textContent = '—';
                document.getElementById('previousWeightStat').textContent = '—';
                document.getElementById('weightChangeStat').textContent = '—';
                document.getElementById('weightCountStat').textContent = '—';
                document.getElementById('bmiHistoryChart').innerHTML = '<p class="empty-state">Sign in to view your private BMI history.</p>';
                return;
            }
            if (!response.ok) throw new Error(data.error || 'Could not load weight history.');
            if (!data.items?.length) {
                weightHistoryRows.innerHTML = '<tr><td colspan="6">No weight measurements saved yet.</td></tr>';
                document.getElementById('weightChart').innerHTML = '<p class="empty-state">No saved measurements yet. Save a weight entry to build this chart.</p>';
                document.getElementById('currentWeightStat').textContent = '—';
                document.getElementById('previousWeightStat').textContent = '—';
                document.getElementById('weightChangeStat').textContent = '—';
                document.getElementById('weightCountStat').textContent = '0';
                await loadBmiHistory();
                return;
            }
            const newestFirst = [...data.items].sort((a, b) => b.date.localeCompare(a.date) || Number(b.id) - Number(a.id));
            const oldestFirst = [...newestFirst].reverse();
            window.NutriCharts?.renderLineChart(document.getElementById('weightChart'),
                oldestFirst.map(item => ({ date: item.date, value: item.weight })), { label: 'Weight', unit: 'kg' });
            document.getElementById('currentWeightStat').textContent = `${Number(newestFirst[0].weight).toFixed(1)} kg`;
            document.getElementById('previousWeightStat').textContent = newestFirst[1] ? `${Number(newestFirst[1].weight).toFixed(1)} kg` : 'Not recorded';
            if (newestFirst[1]) {
                const difference = Number(newestFirst[0].weight) - Number(newestFirst[1].weight);
                document.getElementById('weightChangeStat').textContent = `${difference > 0 ? '+' : ''}${difference.toFixed(1)} kg`;
                document.getElementById('weightChangeStat').classList.toggle('change-up', difference > 0);
                document.getElementById('weightChangeStat').classList.toggle('change-down', difference < 0);
            } else document.getElementById('weightChangeStat').textContent = '—';
            document.getElementById('weightCountStat').textContent = String(newestFirst.length);
            weightHistoryRows.replaceChildren(...data.items.map(item => {
                const row = document.createElement('tr');
                const date = document.createElement('td'); date.textContent = item.date;
                const weight = document.createElement('td'); weight.textContent = `${Number(item.weight).toFixed(1)} kg`;
                const height = document.createElement('td'); height.textContent = item.heightCm == null ? 'Unavailable' : `${Number(item.heightCm).toFixed(1)} cm`;
                const bmi = document.createElement('td'); bmi.textContent = item.bmi == null ? 'Unavailable' : Number(item.bmi).toFixed(2);
                const category = document.createElement('td'); category.textContent = bmiCategory(item.bmi);
                const action = document.createElement('td'); action.className = 'measurement-actions';
                const edit = document.createElement('button'); edit.className = 'btn btn-secondary btn-small'; edit.type = 'button'; edit.textContent = 'Edit';
                const remove = document.createElement('button'); remove.className = 'btn-danger-sm'; remove.type = 'button'; remove.textContent = 'Delete';
                edit.addEventListener('click', () => editMeasurement(item, row));
                remove.addEventListener('click', async () => {
                    if (!confirm('Delete this weight and BMI measurement?')) return;
                    try {
                        const result = await fetch(`${API_BASE}/api/health/weight-history/${encodeURIComponent(item.id)}`, { method: 'DELETE' });
                        const body = await result.json();
                        if (!result.ok) throw new Error(body.error || 'Could not delete the measurement.');
                        weightHistoryStatus.textContent = 'Measurement deleted.';
                        await loadWeightHistory();
                    } catch (error) { weightHistoryStatus.textContent = error.message; }
                });
                action.append(edit, remove);
                row.append(date, weight, height, bmi, category, action);
                return row;
            }));
            await loadBmiHistory();
        } catch (error) {
            weightHistoryRows.innerHTML = `<tr><td colspan="6">${escapeHtml(error.message)}</td></tr>`;
            document.getElementById('weightChart').innerHTML = `<p class="empty-state">${escapeHtml(error.message)}</p>`;
        }
    }

    function bmiCategory(value) {
        if (value == null || !Number.isFinite(Number(value))) return 'Unavailable';
        const bmi = Number(value);
        return bmi < 18.5 ? 'Underweight' : bmi < 25 ? 'Normal' : bmi < 30 ? 'Overweight' : 'Obesity';
    }

    async function loadBmiHistory() {
        const target = document.getElementById('bmiHistoryChart');
        if (!target) return;
        const period = document.getElementById('bmiHistoryPeriod')?.value || 'all';
        target.innerHTML = '<p class="empty-state">Loading BMI history…</p>';
        try {
            const response = await fetch(`${API_BASE}/api/health/bmi-history?period=${encodeURIComponent(period)}`);
            const data = await response.json();
            if (!response.ok) throw new Error(data.error || 'Could not load BMI history.');
            const newestFirst = [...(data.items || [])].sort((a, b) => b.date.localeCompare(a.date) || Number(b.id) - Number(a.id));
            const oldestFirst = [...newestFirst].reverse();
            if (!oldestFirst.length) {
                target.innerHTML = '<p class="empty-state">No BMI records for this range. New measurements with a valid height and weight will appear here. Older entries without a verified height remain unavailable.</p>';
                setBmiStats([]);
                return;
            }
            window.NutriCharts?.renderLineChart(target,
                oldestFirst.map(item => ({ date: item.date, value: item.bmi })), { label: 'BMI', unit: 'BMI' });
            setBmiStats(newestFirst);
        } catch (error) {
            target.innerHTML = `<p class="empty-state">${escapeHtml(error.message)}</p>`;
            setBmiStats([]);
        }
    }

    function setBmiStats(items) {
        const current = document.getElementById('currentBmiStat');
        if (!current) return;
        const previous = document.getElementById('previousBmiStat');
        const change = document.getElementById('bmiChangeStat');
        const count = document.getElementById('bmiCountStat');
        current.textContent = items.length ? `${Number(items[0].bmi).toFixed(2)} · ${bmiCategory(items[0].bmi)}` : '—';
        previous.textContent = items.length > 1 ? `${Number(items[1].bmi).toFixed(2)} · ${bmiCategory(items[1].bmi)}` : 'Not recorded';
        change.textContent = items.length > 1 ? `${Number(items[0].bmi) - Number(items[1].bmi) > 0 ? '+' : ''}${(Number(items[0].bmi) - Number(items[1].bmi)).toFixed(2)}` : '—';
        count.textContent = String(items.length);
        change.classList.toggle('change-up', items.length > 1 && Number(items[0].bmi) > Number(items[1].bmi));
        change.classList.toggle('change-down', items.length > 1 && Number(items[0].bmi) < Number(items[1].bmi));
    }

    function editMeasurement(item, row) {
        row.replaceChildren();
        const dateCell = document.createElement('td'), weightCell = document.createElement('td'), heightCell = document.createElement('td');
        const bmiCell = document.createElement('td'), categoryCell = document.createElement('td'), actionCell = document.createElement('td');
        const date = document.createElement('input'); date.type = 'date'; date.value = item.date; date.setAttribute('aria-label', 'Recording date');
        const weight = document.createElement('input'); weight.type = 'number'; weight.min = '0.1'; weight.max = '500'; weight.step = '0.1'; weight.value = item.weight; weight.setAttribute('aria-label', 'Weight in kilograms');
        const height = document.createElement('input'); height.type = 'number'; height.min = '80'; height.max = '250'; height.step = '0.1'; height.value = item.heightCm ?? ''; height.setAttribute('aria-label', 'Height in centimeters');
        const preview = document.createElement('span'); preview.className = 'edit-bmi-preview';
        const showPreview = () => { const w = Number(weight.value), h = Number(height.value); preview.textContent = w > 0 && h >= 80 && h <= 250 ? (w / ((h / 100) ** 2)).toFixed(2) : '—'; };
        weight.addEventListener('input', showPreview); height.addEventListener('input', showPreview); showPreview();
        dateCell.append(date); weightCell.append(weight); heightCell.append(height); bmiCell.append(preview);
        categoryCell.textContent = 'Recalculated on save';
        const save = document.createElement('button'); save.className = 'btn btn-primary btn-small'; save.type = 'button'; save.textContent = 'Save';
        const cancel = document.createElement('button'); cancel.className = 'btn btn-secondary btn-small'; cancel.type = 'button'; cancel.textContent = 'Cancel';
        save.addEventListener('click', async () => {
            save.disabled = true;
            try {
                const response = await fetch(`${API_BASE}/api/health/weight-history/${encodeURIComponent(item.id)}`, {
                    method: 'PUT', headers: { 'Content-Type': 'application/json' },
                    body: JSON.stringify({ weight: Number(weight.value), heightCm: Number(height.value), date: date.value })
                });
                const result = await response.json();
                if (!response.ok) throw new Error(result.error || 'Could not update this measurement.');
                weightHistoryStatus.textContent = 'Measurement updated and BMI recalculated.';
                await loadWeightHistory();
            } catch (error) { weightHistoryStatus.textContent = error.message; save.disabled = false; }
        });
        cancel.addEventListener('click', () => loadWeightHistory());
        actionCell.className = 'measurement-actions'; actionCell.append(save, cancel);
        row.append(dateCell, weightCell, heightCell, bmiCell, categoryCell, actionCell);
    }

    const reportDate = document.getElementById('reportDate');
    const reportSummary = document.getElementById('reportSummary');
    let reportRows = [];
    if (reportDate) reportDate.value = new Date().toISOString().slice(0, 10);
    const loadReportButton = document.getElementById('loadReport');
    if (loadReportButton) loadReportButton.addEventListener('click', loadNutritionReport);
    const exportReportButton = document.getElementById('exportReport');
    if (exportReportButton) exportReportButton.addEventListener('click', exportNutritionReport);

    async function loadNutritionReport() {
        const days = Number(document.getElementById('reportPeriod').value);
        const end = new Date(`${reportDate.value}T12:00:00`);
        if (!Number.isFinite(end.getTime())) {
            reportSummary.textContent = 'Choose a valid report date.';
            return;
        }
        reportSummary.textContent = 'Loading saved meal totals…';
        exportReportButton.disabled = true;
        try {
            const dates = Array.from({ length: days }, (_, index) => {
                const date = new Date(end);
                date.setDate(end.getDate() - (days - index - 1));
                return date.toISOString().slice(0, 10);
            });
            reportRows = await Promise.all(dates.map(async date => {
                const response = await fetch(`${API_BASE}/api/nutrition?date=${encodeURIComponent(date)}`);
                if (!response.ok) throw new Error(`Could not load ${date} (HTTP ${response.status}).`);
                return response.json();
            }));
            const total = reportRows.reduce((sum, row) => ({
                calories: sum.calories + Number(row.totalCalories || 0),
                protein: sum.protein + Number(row.totalProtein || 0),
                carbs: sum.carbs + Number(row.totalCarbs || 0),
                fats: sum.fats + Number(row.totalFats || 0)
            }), { calories: 0, protein: 0, carbs: 0, fats: 0 });
            reportSummary.innerHTML = `<p><strong>${days === 1 ? 'Daily' : days === 7 ? 'Weekly' : '30-day'} nutrition summary</strong> (${dates[0]} to ${dates[dates.length - 1]})</p><p>${total.calories.toFixed(1)} kcal · Protein ${total.protein.toFixed(1)} g · Carbohydrates ${total.carbs.toFixed(1)} g · Fat ${total.fats.toFixed(1)} g</p>`;
            exportReportButton.disabled = false;
        } catch (error) {
            reportRows = [];
            reportSummary.textContent = `${error.message} Check that the Java API and database are available.`;
        }
    }

    function exportNutritionReport() {
        if (!reportRows.length) return;
        const lines = ['Date,Calories (kcal),Protein (g),Carbohydrates (g),Fat (g)'];
        reportRows.forEach(row => lines.push([
            row.date, row.totalCalories, row.totalProtein, row.totalCarbs, row.totalFats
        ].join(',')));
        const link = document.createElement('a');
        link.href = URL.createObjectURL(new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8' }));
        link.download = 'nutritrack-nutrition-report.csv';
        link.click();
        URL.revokeObjectURL(link.href);
    }

    async function loadProteinRecommendations() {
        const proteinTarget = document.getElementById('proteinRecommendations');
        if (!proteinTarget) return;
        try {
            const response = await fetch(`${API_BASE}/api/foods?sortBy=PROTEIN&asc=false`);
            if (!response.ok) throw new Error(`Food catalog request failed (HTTP ${response.status}).`);
            const foods = await response.json();
            const makeCards = (target, ranked, metric, unitLabel, empty, detail = null, servingLabel = null) => {
                if (!target) return;
                if (!ranked.length) { target.replaceChildren(Object.assign(document.createElement('p'), { className: 'empty-state', textContent: empty })); return; }
                target.replaceChildren(...ranked.map((food, index) => {
                    const card = document.createElement('article'); card.className = `recommendation-card${index === 0 ? ' recommendation-featured' : ''}`;
                    const category = document.createElement('span'); category.className = 'food-category'; category.textContent = food.categoryName || 'Uncategorized';
                    const name = document.createElement('h4'); name.textContent = food.foodName;
                    const value = document.createElement('strong'); value.className = 'recommendation-value'; value.textContent = `${metric(food).toFixed(1)} ${unitLabel}`;
                    const serving = document.createElement('span'); serving.className = 'serving-note'; serving.textContent = servingLabel ? servingLabel(food) : `per ${Number(food.defaultServingSize)} ${food.servingUnit || 'serving'}`;
                    const meta = document.createElement('div'); meta.className = 'recommendation-metric'; meta.append(value, serving);
                    if (detail) { const extra = document.createElement('span'); extra.className = 'serving-note'; extra.textContent = detail(food); meta.append(extra); }
                    card.append(category, name, meta); return card;
                }));
            };
            const valid = foods.filter(food => Number.isFinite(Number(food.calories)) && Number.isFinite(Number(food.protein)));
            const by = field => [...valid].sort((a, b) => Number(a[field]) - Number(b[field]));
            const gramsServing = food => /^(g|gram|grams)$/i.test(String(food.servingUnit || '').trim());
            const proteinValue = food => gramsServing(food) && Number(food.defaultServingSize) > 0
                ? Number(food.protein) * 100 / Number(food.defaultServingSize) : Number(food.protein);
            const proteinRank = [...valid].sort((a, b) => Number(gramsServing(a) !== gramsServing(b)) * (gramsServing(a) ? -1 : 1)
                || proteinValue(b) - proteinValue(a)).slice(0, 8);
            makeCards(proteinTarget, proteinRank, proteinValue, 'g protein', 'Add foods to your catalog to see protein suggestions.', null,
                food => gramsServing(food) ? 'per 100 g' : `per ${Number(food.defaultServingSize)} ${food.servingUnit || 'serving'}`);
            makeCards(document.getElementById('lowCalRecommendations'), by('calories').slice(0, 4), f => Number(f.calories), 'kcal', 'No catalog calorie values are available.');
            const profiles = valid.filter(f => Number.isFinite(Number(f.carbohydrates)) && Number.isFinite(Number(f.fats))
                && Number(f.calories) > 0 && Number(f.protein) + Number(f.carbohydrates) + Number(f.fats) > 0)
                .sort((a, b) => a.foodName.localeCompare(b.foodName)).slice(0, 4);
            makeCards(document.getElementById('balancedRecommendations'), profiles,
                f => Number(f.calories), 'kcal', 'The catalog has no complete macro profiles yet.',
                f => `Protein ${Number(f.protein).toFixed(1)} g · Carbs ${Number(f.carbohydrates).toFixed(1)} g · Fat ${Number(f.fats).toFixed(1)} g`);
        } catch (error) {
            [proteinTarget, document.getElementById('lowCalRecommendations'), document.getElementById('balancedRecommendations')].forEach(target => {
                if (target) target.textContent = `${error.message} Check the Java API and database connection.`;
            });
        }
    }
    loadProteinRecommendations();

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
                <td>${escapeHtml(food.barcodeNumber || food.internalBarcode || '—')}</td>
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
        resetProductChoices();
        setSelectedBrand(food.brandName || '');
        document.getElementById('servingUnit').disabled = false;
        setServingUnit(food.servingUnit || 'grams');
        document.getElementById('defaultServingSize').value = food.defaultServingSize;
        servingQuantityInput.value = '1';
        const values = {
            calories: food.calories, protein: food.protein, carbohydrates: food.carbohydrates,
            fats: food.fats, fiber: food.fiber, sugar: food.sugar,
            saturatedFat: food.saturatedFat, sodium: food.sodium
        };
        nutrientFields.forEach(id => { document.getElementById(id).value = values[id] ?? ''; });
        setNutritionBaseline(values, food.defaultServingSize, food.servingUnit || 'grams');
        document.getElementById('barcodeNumber').value = food.barcodeNumber || '';
        document.getElementById('barcodeNumber').placeholder = food.barcodeNumber ? '' : 'Barcode unavailable';
        assignInternalBarcode(food.internalBarcode || '');
        selectedNutritionSource = food.nutritionSource || 'LOCAL_CATALOG';
        if (![...foodCategory.options].some(option => option.value === food.categoryName)) {
            foodCategory.add(new Option(food.categoryName, food.categoryName));
        }
        foodCategory.value = food.categoryName || 'Other';
        submitFoodButton.disabled = false;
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
            brandName: brandSelect.value === '__custom__' ? customBrandInput.value.trim() : brandSelect.value.trim(),
            categoryName: foodCategory.value,
            barcodeNumber: /^\d{8,14}$/.test(document.getElementById('barcodeNumber').value.trim())
                ? document.getElementById('barcodeNumber').value.trim() : '',
            internalBarcode: document.getElementById('internalBarcode').value.trim(),
            nutritionSource: selectedNutritionSource,
            servingUnit: document.getElementById('servingUnit').value,
            defaultServingSize: parseFloat(document.getElementById('defaultServingSize').value)
                * parseFloat(servingQuantityInput.value || '1'),
            calories: parseFloat(document.getElementById('calories').value),
            protein: parseFloat(document.getElementById('protein').value),
            carbohydrates: parseFloat(document.getElementById('carbohydrates').value),
            fats: parseFloat(document.getElementById('fats').value),
            fiber: nullableInputValue('fiber'),
            sugar: nullableInputValue('sugar'),
            saturatedFat: nullableInputValue('saturatedFat'),
            sodium: nullableInputValue('sodium')
        };

        try {
            const response = await fetch(`${API_BASE}/api/foods`, {
                method: editingFoodId ? 'PUT' : 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(payload)
            });

            const result = await response.json();

            if (response.ok && result.success) {
                if (brandSelect.value === '__custom__' && payload.brandName) {
                    const customBrands = savedCustomBrands();
                    if (!customBrands.some(name => name.toLowerCase() === payload.brandName.toLowerCase())) {
                        customBrands.push(payload.brandName);
                        try { localStorage.setItem(CUSTOM_BRANDS_KEY, JSON.stringify(customBrands)); }
                        catch (error) { /* Saving the food remains successful if browser storage is disabled. */ }
                    }
                    addCustomBrandOption(payload.brandName);
                }
                showToast(`Food '${payload.foodName}' ${editingFoodId ? 'updated' : 'added'} successfully!`, 'success');
                addFoodForm.reset();
                document.getElementById('defaultServingSize').value = '100';
                servingQuantityInput.value = '1';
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
            const availableCategories = [...new Set([...defaultFoodCategories, ...categories])]
                .sort((a, b) => a.localeCompare(b));
            const selectedCategory = foodCategory.value || 'Other';
            foodCategory.replaceChildren(...availableCategories.map(name => new Option(name, name)));
            if (![...foodCategory.options].some(option => option.value === selectedCategory)) {
                foodCategory.add(new Option(selectedCategory, selectedCategory));
            }
            foodCategory.value = selectedCategory;
            const currentFilter = categoryFilter.value;
            categoryFilter.replaceChildren(new Option('All categories', ''));
            availableCategories.forEach(name => categoryFilter.add(new Option(name, name)));
            categoryFilter.value = availableCategories.includes(currentFilter) ? currentFilter : '';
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


