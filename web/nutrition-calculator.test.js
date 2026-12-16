const test = require('node:test');
const assert = require('node:assert/strict');
const nutrition = require('./nutrition-calculator.js');

const per100g = {
    referenceSize: 100,
    referenceUnit: 'grams',
    nutrients: { calories: 594, protein: 8.8, carbohydrates: 45.7, fats: 39.9, fiber: 8.5 }
};

test('scales all known source nutrients to 50 g and 200 g without cumulative math', () => {
    assert.deepEqual(nutrition.calculate(per100g, 50, 'grams').values,
        { calories: 297, protein: 4.4, carbohydrates: 22.85, fats: 19.95, fiber: 4.25 });
    assert.equal(nutrition.calculate(per100g, 200, 'grams').values.calories, 1188);
    assert.equal(nutrition.calculate(per100g, 50, 'grams').values.calories, 297);
});

test('converts kg, oz, lb and metric mass units correctly', () => {
    assert.equal(nutrition.convertQuantity(per100g, 1, 'kg', 'grams'), 1000);
    assert.equal(nutrition.convertQuantity(per100g, 1, 'oz', 'grams'), 28.349523125);
    assert.equal(nutrition.convertQuantity(per100g, 1, 'lb', 'grams'), 453.59237);
    assert.equal(nutrition.convertQuantity(per100g, 1000, 'mg', 'grams'), 1);
    assert.ok(Math.abs(nutrition.calculate(per100g, 1, 'kg').values.calories - 5940) < 1e-9);
});

test('repeated unit changes preserve the physical amount and nutrition', () => {
    let qty = 50;
    let unit = 'grams';
    for (const next of ['kg', 'oz', 'grams', 'lb', 'grams']) {
        qty = nutrition.convertQuantity(per100g, qty, unit, next);
        unit = next;
    }
    assert.ok(Math.abs(qty - 50) < 1e-10);
    assert.ok(Math.abs(nutrition.calculate(per100g, qty, unit).values.calories - 297) < 1e-9);
});

test('supports pieces only when this food has a known piece weight', () => {
    const knownPiece = { ...per100g, gramsPerPiece: 30 };
    assert.equal(nutrition.convertQuantity(knownPiece, 100, 'grams', 'pieces'), 100 / 30);
    assert.equal(nutrition.calculate(knownPiece, 1, 'pieces').values.calories, 178.2);
    assert.equal(nutrition.convertQuantity(per100g, 100, 'grams', 'pieces'), null);
    assert.match(nutrition.calculate(per100g, 1, 'pieces').reason, /No reliable conversion/);
});

test('uses known density for volume conversions and rejects unknown density', () => {
    const milk = { ...per100g, gramsPerMl: 1.03 };
    assert.equal(nutrition.convertQuantity(milk, 100, 'grams', 'ml'), 100 / 1.03);
    assert.ok(Math.abs(nutrition.calculate(milk, 100, 'ml').values.calories - (594 * 1.03)) < 1e-9);
    assert.equal(nutrition.convertQuantity(per100g, 100, 'grams', 'ml'), null);
});

test('uses USDA per-volume portion values without assuming water density', () => {
    const beverage = {
        referenceSize: 100, referenceUnit: 'ml',
        nutrients: { calories: 42, protein: 3.4, carbohydrates: 5, fats: 1 },
        referenceWeightGrams: 103, gramsPerMl: 1.03
    };
    assert.deepEqual(nutrition.calculate(beverage, 250, 'ml').values,
        { calories: 105, protein: 8.5, carbohydrates: 12.5, fats: 2.5 });
    assert.equal(nutrition.calculate(beverage, 1, 'l').values.calories, 420);
});

test('volume database values provide volume nutrition even without a mass density', () => {
    const profile = { ...per100g, nutrientsPer100ml: { calories: 12, protein: 0.2, carbohydrates: 2, fats: 0.1 } };
    assert.equal(nutrition.calculate(profile, 250, 'ml').values.calories, 30);
    assert.equal(nutrition.convertQuantity(profile, 100, 'grams', 'ml'), null);
});

test('invalid quantities and missing source nutrients are never fabricated', () => {
    assert.equal(nutrition.calculate(per100g, 0, 'grams').ok, false);
    assert.equal(nutrition.calculate(per100g, -2, 'grams').ok, false);
    const incomplete = { ...per100g, nutrients: { calories: null } };
    assert.equal(nutrition.calculate(incomplete, 100, 'grams').values.protein, undefined);
});

test('supports source-specific reference units without inventing conversions', () => {
    const pack = { referenceSize: 1, referenceUnit: 'container', nutrients: { calories: 240, protein: 8 } };
    assert.deepEqual(nutrition.calculate(pack, 2, 'container').values, { calories: 480, protein: 16 });
    assert.ok(nutrition.availableUnits(pack).includes('container'));
    assert.equal(nutrition.calculate(pack, 200, 'grams').ok, false);
});

test('sums adjusted nutrients for multiple selected foods', () => {
    const totals = nutrition.sum([
        { calories: 100, protein: 5, carbohydrates: 10, fats: 3, fiber: 2, sugar: 4, saturatedFat: 1, sodium: 100 },
        { calories: 200, protein: 10, carbohydrates: 20, fats: 5, fiber: 3, sugar: 6, saturatedFat: 2, sodium: 200 }
    ]);
    assert.deepEqual(totals, {
        calories: { value: 300, missing: 0 },
        protein: { value: 15, missing: 0 },
        carbohydrates: { value: 30, missing: 0 },
        fats: { value: 8, missing: 0 },
        fiber: { value: 5, missing: 0 },
        sugar: { value: 10, missing: 0 },
        saturatedFat: { value: 3, missing: 0 },
        sodium: { value: 300, missing: 0 }
    });
});

test('marks a total partial when any selected food lacks a nutrient', () => {
    assert.deepEqual(nutrition.sum([{ calories: 100 }, { calories: null }]).calories,
        { value: 100, missing: 1 });
});
