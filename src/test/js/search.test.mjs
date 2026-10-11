// Run with: node --test "src/test/js/*.test.mjs"
import {test} from 'node:test';
import assert from 'node:assert/strict';
import {filterItems, isActive, normalize, parseQuery} from '../../main/resources/public/js/search.js';

const lesson = {type: 'LESSON_EVENT', data: {subject: 'Język polski', teacher: 'Szymańska Ewelina', categoryLabel: 'Sprawdzian', room: '70'}};
const grade = {type: 'SUBJECT_GRADE', data: {subject: 'Matematyka', grade: {value: '5', category: 'Kartkówka', teacher: 'Kamiński Piotr'}}};
const notice = {type: 'SCHOOL_NOTICE', data: {text: 'Rozpoczęcie roku szkolnego'}};
const items = [lesson, grade, notice];

test('ignores case and Polish diacritics', () => {
    assert.equal(normalize('Język ŁÓDŹ'), 'jezyk lodz');
    assert.deepEqual(filterItems(items, 'jezyk'), [lesson]);
    assert.deepEqual(filterItems(items, 'SZYMANSKA'), [lesson]);
});

test('requires every word', () => {
    assert.deepEqual(filterItems(items, 'jezyk sprawdzian'), [lesson]);
    assert.deepEqual(filterItems(items, 'jezyk kartkowka'), []);
});

test('searches nested values', () => {
    assert.deepEqual(filterItems(items, 'kaminski'), [grade]);
});

test('excludes words starting with a dash', () => {
    assert.deepEqual(filterItems(items, '-matematyka'), [lesson, notice]);
    assert.deepEqual(filterItems(items, '-matematyka -szkolnego'), [lesson]);
});

test('matches the item type too', () => {
    assert.deepEqual(filterItems(items, 'school_notice'), [notice]);
});

test('keeps everything for an empty query', () => {
    assert.equal(filterItems(items, ''), items);
    assert.equal(filterItems(items, '  - '), items);
    assert.equal(isActive(' - '), false);
    assert.equal(isActive('-religia'), true);
});

test('splits include and exclude words', () => {
    assert.deepEqual(parseQuery('Polski -Ewelina'), {include: ['polski'], exclude: ['ewelina']});
});
