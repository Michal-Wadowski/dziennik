import {capitalize, el, empty, formatDay} from '../dom.js';

const TYPE_CLASSES = {ABSENCE: 'kind-test', EXCUSED_ABSENCE: 'kind-notice', LATE: 'kind-quiz', RELEASED: 'kind-info'};

export function render(items) {
    if (items.length === 0) {
        return empty('Brak nieobecności i spóźnień');
    }
    const entries = items.map(item => item.data)
        .sort((first, second) => second.date.localeCompare(first.date) || first.lessonNumber - second.lessonNumber);
    return el('table', {class: 'rows'},
        el('thead', {}, el('tr', {},
            el('th', {}, 'Dzień'), el('th', {}, 'Lekcja'), el('th', {}, 'Przedmiot'), el('th', {}, 'Rodzaj'), el('th', {}, 'Nauczyciel'))),
        el('tbody', {}, entries.map(entry => el('tr', {},
            el('td', {}, formatDay(entry.date)),
            el('td', {}, entry.lessonNumber),
            el('td', {}, entry.subject),
            el('td', {}, el('span', {class: `badge ${TYPE_CLASSES[entry.type] ?? ''}`}, capitalize(entry.typeLabel)),
                entry.schoolTrip ? ' (wycieczka)' : null),
            el('td', {}, entry.teacher)))));
}
