import {el, empty, formatTime, groupBy, isoDate, parseDate, todayIso} from '../dom.js';

const WEEKDAY_NAMES = ['Nd', 'Pn', 'Wt', 'Śr', 'Cz', 'Pt', 'So'];
const SATURDAY = 6;
const SUNDAY = 0;
const DAYS_IN_WEEK = 7;

/** Stored weeks ("2026-10-05_2026-10-11"), newest first. */
export function weeks(items) {
    return [...new Set(items.map(item => item.scope))].sort().reverse();
}

export function weekContaining(weekScopes, date) {
    return weekScopes.find(week => {
        const [from, to] = week.split('_');
        return from <= date && date <= to;
    });
}

export function weekLabel(week) {
    const [from, to] = week.split('_');
    return `${from.slice(8, 10)}.${from.slice(5, 7)} – ${to.slice(8, 10)}.${to.slice(5, 7)}.${to.slice(0, 4)}`;
}

/** Grid of lesson numbers by days; weekend columns only when they have lessons. */
export function render(items, week) {
    const lessons = items.filter(item => item.scope === week).map(item => item.data);
    if (lessons.length === 0) {
        return empty('Brak planu lekcji dla tego tygodnia');
    }
    const [from] = week.split('_');
    const monday = parseDate(from);
    const days = Array.from({length: DAYS_IN_WEEK}, (unused, offset) => {
        const day = new Date(monday);
        day.setDate(monday.getDate() + offset);
        return day;
    }).filter(day => ![SATURDAY, SUNDAY].includes(day.getDay()) || lessons.some(lesson => lesson.date === isoDate(day)));
    const byNumber = groupBy(lessons, lesson => lesson.lessonNumber);
    const numbers = [...byNumber.keys()].sort((first, second) => first - second);
    const today = todayIso();

    return el('table', {class: 'timetable'},
        el('thead', {}, el('tr', {},
            el('th', {}, 'Nr'),
            days.map(day => el('th', {class: isoDate(day) === today ? 'today' : null},
                `${WEEKDAY_NAMES[day.getDay()]} ${day.getDate()}.${String(day.getMonth() + 1).padStart(2, '0')}`)))),
        el('tbody', {}, numbers.map(number => {
            const slot = byNumber.get(number);
            return el('tr', {},
                el('th', {}, el('div', {}, number), el('div', {class: 'hours'}, `${formatTime(slot[0].from)}–${formatTime(slot[0].to)}`)),
                days.map(day => el('td', {class: isoDate(day) === today ? 'today' : null},
                    slot.filter(lesson => lesson.date === isoDate(day)).map(lesson =>
                        el('div', {class: 'lesson'},
                            el('strong', {}, lesson.subject),
                            el('div', {class: 'meta'}, [lesson.teacher, lesson.room ? `sala ${lesson.room}` : null].filter(Boolean).join(' · ')))))));
        })));
}
