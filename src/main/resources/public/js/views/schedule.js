import {capitalize, currentMonth, el, empty, formatDateTime, formatDay, formatTime, groupBy, isoDate, parseDate, showDetails, todayIso} from '../dom.js';

const CATEGORY_CLASSES = {TEST: 'kind-test', QUIZ: 'kind-quiz', OTHER_INFORMATION: 'kind-info'};
const WEEKDAYS = ['Pn', 'Wt', 'Śr', 'Cz', 'Pt', 'So', 'Nd'];
const DAYS_IN_WEEK = 7;
const LEGEND = [['kind-test', 'Sprawdzian'], ['kind-quiz', 'Kartkówka'], ['kind-info', 'Inne informacje'],
    ['kind-absence', 'Nieobecność nauczyciela'], ['kind-meeting', 'Zebranie'], ['kind-cancelled', 'Odwołane / zastępstwo'],
    ['kind-notice', 'Szkoła']];

/** Badge, colour, title and detail rows of a schedule entry, shared by the list and the calendar. */
function describe(item) {
    const data = item.data;
    switch (item.type) {
        case 'LESSON_EVENT':
            return {
                badge: capitalize(data.categoryLabel),
                css: CATEGORY_CLASSES[data.category] ?? 'kind-info',
                title: data.subject ?? capitalize(data.categoryLabel),
                meta: [lesson(data.lessonNumber) ?? hours(data.hours), room(data.room), data.teacher],
                text: data.description,
                details: [['Przedmiot', data.subject], ['Lekcja', data.lessonNumber || null], ['Godziny', hours(data.hours)], ['Sala', data.room],
                    ['Nauczyciel', data.teacher], ['Opis', data.description], ['Dodano', formatDateTime(data.addedAt)]],
            };
        case 'TEACHER_ABSENCE':
            return {
                badge: 'Nieobecność nauczyciela',
                css: 'kind-absence',
                title: data.teacher,
                chip: `Nieob. ${data.teacher}`,
                meta: [hours(data.hours) ?? 'cały dzień'],
                details: [['Nauczyciel', data.teacher], ['Godziny', hours(data.hours) ?? 'cały dzień']],
            };
        case 'PARENT_MEETING':
            return {
                badge: 'Zebranie',
                css: 'kind-meeting',
                title: data.topic,
                meta: [formatTime(data.time), room(data.room), data.teacher],
                text: data.description,
                details: [['Temat', data.topic], ['Godzina', formatTime(data.time)], ['Sala', data.room], ['Nauczyciel', data.teacher],
                    ['Opis', data.description]],
            };
        case 'CANCELLED_LESSON':
            return {
                badge: 'Odwołane',
                css: 'kind-cancelled',
                title: data.subject,
                chip: `Odwołane: ${data.subject}`,
                meta: [lesson(data.lessonNumber), data.teacher],
                details: [['Przedmiot', data.subject], ['Lekcja', data.lessonNumber], ['Nauczyciel', data.teacher]],
            };
        case 'SUBSTITUTION':
            return {
                badge: 'Zastępstwo',
                css: 'kind-cancelled',
                title: data.subject,
                chip: `Zastępstwo: ${data.subject}`,
                meta: [lesson(data.lessonNumber), data.teacher],
                details: [['Przedmiot', data.subject], ['Lekcja', data.lessonNumber], ['Zastępstwo z', data.teacher]],
            };
        case 'SCHOOL_NOTICE':
            return {badge: 'Szkoła', css: 'kind-notice', title: data.text, meta: [], details: [['Informacja', data.text]]};
        default:
            return {badge: 'Inne', css: '', title: data.text ?? item.type, meta: [], details: [['Treść', data.text]]};
    }
}

function lesson(number) {
    return number ? `lekcja ${number}` : null;
}

function hours(range) {
    return range ? `${formatTime(range.from)}–${formatTime(range.to)}` : null;
}

function room(name) {
    return name ? `sala ${name}` : null;
}

function open(item) {
    const description = describe(item);
    showDetails(`${description.badge}: ${description.title}`, [['Data', formatDay(item.data.date)], ...description.details]);
}

function sortedByDate(items) {
    return [...items].sort((first, second) => first.data.date.localeCompare(second.data.date)
        || (first.data.lessonNumber ?? 0) - (second.data.lessonNumber ?? 0));
}

export function renderList(items) {
    if (items.length === 0) {
        return empty('Brak wpisów w terminarzu');
    }
    const today = todayIso();
    return el('div', {}, [...groupBy(sortedByDate(items), item => item.data.date)].map(([date, dayItems]) =>
        el('section', {class: `day${date === today ? ' today' : ''}${date < today ? ' past' : ''}`},
            el('h2', {}, formatDay(date) + (date === today ? ' — dziś' : '')),
            dayItems.map(item => {
                const description = describe(item);
                return el('article', {class: 'card'},
                    el('span', {class: `badge ${description.css}`}, description.badge),
                    el('h3', {}, description.title),
                    el('div', {class: 'meta'}, description.meta.filter(Boolean).join(' · ')),
                    description.text ? el('div', {class: 'text'}, description.text) : null);
            }))));
}

/** Month grid starting on Monday; a chip per entry opens its details. */
export function renderCalendar(items, month) {
    const shownMonth = month ?? currentMonth();
    const first = parseDate(`${shownMonth}-01`);
    const start = new Date(first);
    start.setDate(first.getDate() - ((first.getDay() + DAYS_IN_WEEK - 1) % DAYS_IN_WEEK));
    const byDate = groupBy(sortedByDate(items), item => item.data.date);
    const today = todayIso();

    const cells = [];
    for (let day = new Date(start); day.getMonth() === first.getMonth() || day < first || cells.length % DAYS_IN_WEEK !== 0;
         day.setDate(day.getDate() + 1)) {
        const date = isoDate(day);
        const inMonth = day.getMonth() === first.getMonth();
        cells.push(el('div', {class: `cell${inMonth ? '' : ' other'}${date === today ? ' today' : ''}`},
            el('div', {class: 'number'}, day.getDate()),
            (byDate.get(date) ?? []).map(item => {
                const description = describe(item);
                return el('button', {class: `chip ${description.css}`, title: `${description.badge}: ${description.title}`, onClick: () => open(item)},
                    description.chip ?? description.title);
            })));
    }
    return el('div', {},
        el('div', {class: 'calendar'}, WEEKDAYS.map(name => el('div', {class: 'head'}, name)), cells),
        el('div', {class: 'legend'}, LEGEND.map(([css, label]) => el('span', {class: `badge ${css}`}, label))));
}
