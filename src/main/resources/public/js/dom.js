// Small DOM and formatting helpers. Text is always set as text, never as HTML, so data from Librus cannot inject markup.

export function el(tag, attributes = {}, ...children) {
    const element = document.createElement(tag);
    for (const [name, value] of Object.entries(attributes)) {
        if (value === undefined || value === null || value === false) {
            continue;
        }
        if (name.startsWith('on') && typeof value === 'function') {
            element.addEventListener(name.slice(2).toLowerCase(), value);
        } else if (name === 'class') {
            element.className = value;
        } else {
            element.setAttribute(name, value === true ? '' : value);
        }
    }
    append(element, children);
    return element;
}

// Children may be nested arrays (e.g. pairs of elements built by map), so they are flattened fully
function append(parent, children) {
    for (const child of children.flat(Infinity)) {
        if (child === undefined || child === null || child === false) {
            continue;
        }
        parent.append(child instanceof Node ? child : document.createTextNode(String(child)));
    }
}

export function replaceChildren(parent, ...children) {
    parent.replaceChildren();
    append(parent, children);
}

/** "2026-10-05" as a local date (Date parses bare ISO dates as UTC). */
export function parseDate(isoDate) {
    const [year, month, day] = isoDate.split('-').map(Number);
    return new Date(year, month - 1, day);
}

export function isoDate(date) {
    const pad = value => String(value).padStart(2, '0');
    return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function todayIso() {
    return isoDate(new Date());
}

export function currentMonth() {
    return todayIso().slice(0, 7);
}

const DAY_FORMAT = new Intl.DateTimeFormat('pl-PL', {weekday: 'long', day: 'numeric', month: 'long', year: 'numeric'});
const SHORT_DATE_FORMAT = new Intl.DateTimeFormat('pl-PL', {day: 'numeric', month: 'short', year: 'numeric'});
const MONTH_FORMAT = new Intl.DateTimeFormat('pl-PL', {month: 'long', year: 'numeric'});

export function formatDay(isoDateText) {
    return capitalize(DAY_FORMAT.format(parseDate(isoDateText)));
}

export function formatDate(isoDateText) {
    return SHORT_DATE_FORMAT.format(parseDate(isoDateText.slice(0, 10)));
}

export function formatDateTime(isoDateTime) {
    return `${formatDate(isoDateTime)} ${formatTime(isoDateTime.slice(11))}`;
}

export function formatMonth(month) {
    return capitalize(MONTH_FORMAT.format(parseDate(`${month}-01`)));
}

/** "08:00:00" -> "08:00" */
export function formatTime(time) {
    return time ? time.slice(0, 5) : '';
}

export function capitalize(text) {
    return text ? text.charAt(0).toUpperCase() + text.slice(1) : text;
}

export function groupBy(items, keyOf) {
    const groups = new Map();
    for (const item of items) {
        const key = keyOf(item);
        if (!groups.has(key)) {
            groups.set(key, []);
        }
        groups.get(key).push(item);
    }
    return groups;
}

export function empty(message = 'Brak danych') {
    return el('p', {class: 'empty'}, message);
}

/** Opens the details dialog with label/value rows; empty values are skipped. */
export function showDetails(title, rows) {
    const dialog = document.getElementById('details');
    const list = el('dl', {}, rows
        .filter(([, value]) => value !== undefined && value !== null && value !== '')
        .map(([label, value]) => [el('dt', {}, label), el('dd', {}, value)]));
    replaceChildren(document.getElementById('details-body'), el('h3', {}, title), list);
    dialog.showModal();
}
