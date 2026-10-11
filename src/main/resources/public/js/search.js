// Quick text filter over items, independent of the page so it can be tested on its own.
// Every word of the query must appear in the item; a word starting with "-" must not.
// Case and Polish diacritics are ignored, so "jezyk" finds "Język".

const EXCLUDE_PREFIX = '-';

export function normalize(text) {
    return String(text)
        .toLowerCase()
        .replaceAll('ł', 'l')
        .normalize('NFD')
        .replace(/\p{Diacritic}/gu, '');
}

/** Words to include and to exclude; a lone "-" is ignored. */
export function parseQuery(query) {
    const words = normalize(query ?? '').split(/\s+/).filter(Boolean);
    return {
        include: words.filter(word => !word.startsWith(EXCLUDE_PREFIX)),
        exclude: words.filter(word => word.startsWith(EXCLUDE_PREFIX) && word.length > EXCLUDE_PREFIX.length)
            .map(word => word.slice(EXCLUDE_PREFIX.length)),
    };
}

export function isActive(query) {
    const {include, exclude} = parseQuery(query);
    return include.length + exclude.length > 0;
}

export function filterItems(items, query) {
    const {include, exclude} = parseQuery(query);
    if (include.length + exclude.length === 0) {
        return items;
    }
    return items.filter(item => {
        const text = searchableText(item);
        return include.every(word => text.includes(word)) && !exclude.some(word => text.includes(word));
    });
}

// All values of the item's data (nested ones too) plus its type, as one normalized text
function searchableText(item) {
    const values = [];
    collect(item.data, values);
    values.push(item.type);
    return normalize(values.join(' '));
}

function collect(value, values) {
    if (value === null || value === undefined) {
        return;
    }
    if (typeof value === 'object') {
        Object.values(value).forEach(nested => collect(nested, values));
    } else {
        values.push(value);
    }
}
