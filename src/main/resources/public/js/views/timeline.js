import {capitalize, el, empty, formatDay, formatTime, groupBy, todayIso} from '../dom.js';

export function render(items) {
    if (items.length === 0) {
        return empty('Brak zdarzeń w tym okresie');
    }
    const events = items.map(item => item.data)
        .sort((first, second) => second.date.localeCompare(first.date) || (second.time ?? '').localeCompare(first.time ?? ''));
    const today = todayIso();
    return el('div', {}, [...groupBy(events, event => event.date)].map(([date, dayEvents]) =>
        el('section', {class: `day${date === today ? ' today' : ''}`},
            el('h2', {}, formatDay(date)),
            dayEvents.map(event => el('article', {class: 'card timeline-entry'},
                el('span', {class: 'time'}, formatTime(event.time) || '—'),
                el('span', {class: `badge ${event.type === 'GRADE' ? 'kind-info' : 'kind-quiz'}`}, event.type === 'GRADE' ? 'Ocena' : 'Frekwencja'),
                el('div', {},
                    el('strong', {}, `${event.subject}: ${capitalize(event.title)}`),
                    el('div', {class: 'meta'}, event.teacher)))))));
}
