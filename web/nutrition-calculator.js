(function (root, factory) {
    const api = factory();
    if (typeof module === 'object' && module.exports) module.exports = api;
    if (root) root.NutriNutrition = api;
})(typeof globalThis === 'undefined' ? this : globalThis, function () {
    'use strict';

    const MASS = { grams: 1, kg: 1000, mg: 0.001, oz: 28.349523125, lb: 453.59237 };
    const VOLUME = { ml: 1, l: 1000, cup: 236.5882365, tablespoon: 14.7867648, teaspoon: 4.92892159 };
    const COUNT = { pieces: 1, servings: 1 };

    function normalizeUnit(unit) {
        const value = String(unit || '').trim().toLowerCase();
        const aliases = {
            'g': 'grams', 'gram': 'grams', 'grams': 'grams',
            'kilogram': 'kg', 'kilograms': 'kg', 'kg': 'kg',
            'milligram': 'mg', 'milligrams': 'mg', 'mg': 'mg',
            'ounce': 'oz', 'ounces': 'oz', 'oz': 'oz',
            'pound': 'lb', 'pounds': 'lb', 'lb': 'lb',
            'milliliter': 'ml', 'milliliters': 'ml', 'millilitre': 'ml', 'millilitres': 'ml', 'ml': 'ml',
            'liter': 'l', 'liters': 'l', 'litre': 'l', 'litres': 'l', 'l': 'l',
            'cups': 'cup', 'cup': 'cup', 'tablespoons': 'tablespoon', 'tbsp': 'tablespoon', 'tablespoon': 'tablespoon',
            'teaspoons': 'teaspoon', 'tsp': 'teaspoon', 'teaspoon': 'teaspoon',
            'piece': 'pieces', 'pieces': 'pieces', 'serving': 'servings', 'servings': 'servings'
        };
        return aliases[value] || value;
    }

    function family(unit) {
        const normalized = normalizeUnit(unit);
        if (Object.prototype.hasOwnProperty.call(MASS, normalized)) return 'mass';
        if (Object.prototype.hasOwnProperty.call(VOLUME, normalized)) return 'volume';
        if (Object.prototype.hasOwnProperty.call(COUNT, normalized)) return normalized === 'pieces' ? 'pieces' : 'servings';
        return null;
    }

    function toGrams(amount, unit, profile) {
        const normalized = normalizeUnit(unit);
        const kind = family(normalized);
        if (kind === 'mass') return amount * MASS[normalized];
        if (kind === 'pieces' && isPositive(profile.gramsPerPiece)) return amount * profile.gramsPerPiece;
        if (kind === 'volume' && isPositive(profile.gramsPerMl)) return amount * VOLUME[normalized] * profile.gramsPerMl;
        if (kind === 'servings' && normalized === normalizeUnit(profile.referenceUnit)
                && isPositive(profile.referenceWeightGrams) && isPositive(profile.referenceSize)) {
            return amount * profile.referenceWeightGrams / profile.referenceSize;
        }
        return null;
    }

    function toMilliliters(amount, unit) {
        const normalized = normalizeUnit(unit);
        return family(normalized) === 'volume' ? amount * VOLUME[normalized] : null;
    }

    function referenceRatio(profile, amount, unit) {
        const refUnit = normalizeUnit(profile.referenceUnit);
        const refFamily = family(refUnit);
        const selectedFamily = family(unit);
        if (!isPositive(profile.referenceSize)) return null;
        if (refUnit === normalizeUnit(unit)) return amount / profile.referenceSize;
        if (!refFamily || !selectedFamily) return null;
        if (refFamily === 'mass' && selectedFamily === 'mass') {
            return (amount * MASS[normalizeUnit(unit)]) / (profile.referenceSize * MASS[refUnit]);
        }
        if (refFamily === 'volume' && selectedFamily === 'volume') {
            return (amount * VOLUME[normalizeUnit(unit)]) / (profile.referenceSize * VOLUME[refUnit]);
        }
        const selectedGrams = toGrams(amount, unit, profile);
        if (selectedGrams != null) {
            const referenceGrams = isPositive(profile.referenceWeightGrams) ? profile.referenceWeightGrams
                : refFamily === 'mass' ? profile.referenceSize * MASS[refUnit] : null;
            if (isPositive(referenceGrams)) return selectedGrams / referenceGrams;
        }
        const selectedMl = toMilliliters(amount, unit);
        if (selectedMl != null) {
            const referenceMl = isPositive(profile.referenceVolumeMl) ? profile.referenceVolumeMl
                : refFamily === 'volume' ? profile.referenceSize * VOLUME[refUnit] : null;
            if (isPositive(referenceMl)) return selectedMl / referenceMl;
        }
        return null;
    }

    function calculate(profile, amount, unit) {
        const size = Number(amount);
        if (!profile || !isPositive(size)) return { ok: false, reason: 'Enter a serving size greater than zero.' };

        const normalizedUnit = normalizeUnit(unit);
        let ratio = referenceRatio(profile, size, normalizedUnit);
        let nutrientSet = profile.nutrients;
        let setRatio = ratio;

        if (ratio == null && family(normalizedUnit) === 'mass' && profile.nutrientsPer100g) {
            setRatio = size * MASS[normalizedUnit] / 100;
            nutrientSet = profile.nutrientsPer100g;
        } else if (ratio == null && family(normalizedUnit) === 'volume' && profile.nutrientsPer100ml) {
            setRatio = size * VOLUME[normalizedUnit] / 100;
            nutrientSet = profile.nutrientsPer100ml;
        } else if (ratio == null && family(normalizedUnit) === 'volume' && profile.nutrientsPer100g
                && isPositive(profile.gramsPerMl)) {
            setRatio = size * VOLUME[normalizedUnit] * profile.gramsPerMl / 100;
            nutrientSet = profile.nutrientsPer100g;
        }

        if (setRatio == null || !nutrientSet) {
            return { ok: false, reason: `No reliable conversion is available for ${normalizedUnit}. Choose a supported unit for this product.` };
        }
        const values = {};
        Object.keys(nutrientSet).forEach(key => {
            const value = nutrientSet[key];
            values[key] = value == null ? null : Number((value * setRatio).toPrecision(8));
        });
        return { ok: true, values };
    }

    function convertQuantity(profile, amount, fromUnit, toUnit) {
        const size = Number(amount);
        const from = normalizeUnit(fromUnit);
        const to = normalizeUnit(toUnit);
        if (!isPositive(size)) return null;
        if (from === to) return size;
        const fromFamily = family(from);
        const toFamily = family(to);
        if (!fromFamily || !toFamily) return null;
        if (fromFamily === toFamily) {
            if (fromFamily === 'mass') return size * MASS[from] / MASS[to];
            if (fromFamily === 'volume') return size * VOLUME[from] / VOLUME[to];
            return size;
        }
        const grams = toGrams(size, from, profile);
        if (grams != null) {
            if (toFamily === 'mass') return grams / MASS[to];
            if (toFamily === 'volume' && isPositive(profile.gramsPerMl)) {
                return grams / profile.gramsPerMl / VOLUME[to];
            }
            if (toFamily === 'pieces' && isPositive(profile.gramsPerPiece)) {
                return grams / profile.gramsPerPiece;
            }
        }
        const ml = toMilliliters(size, from);
        if (ml != null) {
            if (toFamily === 'volume') return ml / VOLUME[to];
            if (toFamily === 'mass' && isPositive(profile.gramsPerMl)) {
                return ml * profile.gramsPerMl / MASS[to];
            }
        }
        return null;
    }

    function availableUnits(profile) {
        if (!profile) return ['grams', 'kg', 'mg', 'oz', 'lb', 'ml', 'l', 'cup', 'tablespoon', 'teaspoon', 'pieces', 'servings'];
        const refFamily = family(profile.referenceUnit);
        const units = [];
        if (profile.nutrientsPer100g || refFamily === 'mass' || isPositive(profile.referenceWeightGrams)
                || isPositive(profile.gramsPerMl) || isPositive(profile.gramsPerPiece)) {
            units.push('grams', 'kg', 'mg', 'oz', 'lb');
        }
        if (isPositive(profile.gramsPerMl) || isPositive(profile.referenceVolumeMl)
                || profile.nutrientsPer100ml || refFamily === 'volume') {
            units.push('ml', 'l', 'cup', 'tablespoon', 'teaspoon');
        }
        if (isPositive(profile.gramsPerPiece) || normalizeUnit(profile.referenceUnit) === 'pieces') {
            units.push('pieces');
        }
        if (normalizeUnit(profile.referenceUnit) === 'servings'
                || normalizeUnit(profile.referenceUnit) === 'serving') units.push('servings');
        const referenceUnit = normalizeUnit(profile.referenceUnit);
        if (referenceUnit && !units.includes(referenceUnit)) units.push(referenceUnit);
        return units;
    }

    function sum(nutrientRows) {
        const rows = Array.isArray(nutrientRows) ? nutrientRows : [];
        const keys = new Set(rows.flatMap(row => row && typeof row === 'object' ? Object.keys(row) : []));
        const totals = {};
        keys.forEach(key => {
            const values = rows.map(row => row && Object.prototype.hasOwnProperty.call(row, key) ? row[key] : null);
            const known = values.filter(value => value != null && Number.isFinite(Number(value)));
            totals[key] = { value: known.reduce((total, value) => total + Number(value), 0), missing: values.length - known.length };
        });
        return totals;
    }

    function isPositive(value) { return Number.isFinite(Number(value)) && Number(value) > 0; }

    return { normalizeUnit, calculate, convertQuantity, availableUnits, sum };
});
