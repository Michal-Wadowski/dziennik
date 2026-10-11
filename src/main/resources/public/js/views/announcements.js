import {el, empty, formatDate} from '../dom.js';

const PREVIEW_LENGTH = 400;

export function render(items) {
    if (items.length === 0) {
        return empty('Brak ogłoszeń');
    }
    return el('div', {}, [...items]
        .sort((first, second) => second.data.publishedOn.localeCompare(first.data.publishedOn))
        .map(({data}) => el('article', {class: 'card'},
            el('h3', {}, data.title),
            el('div', {class: 'meta'}, `${data.author} · ${formatDate(data.publishedOn)}`),
            content(data.content))));
}

// Long announcements are folded to keep the list scannable
function content(text) {
    if (text.length <= PREVIEW_LENGTH) {
        return el('div', {class: 'text'}, text);
    }
    return el('div', {},
        el('div', {class: 'text'}, `${text.slice(0, PREVIEW_LENGTH)}…`),
        el('details', {}, el('summary', {}, 'Pokaż całość'), el('div', {class: 'text'}, text)));
}
