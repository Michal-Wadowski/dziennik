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

    // Only the table scrolls sideways; the line naming the current lesson stays put above it
    return el('div', {},
        el('p', {class: 'now-lesson', hidden: true}),
        el('div', {class: 'table-scroll'}, el('table', {class: 'timetable'},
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
                        el('div', {class: 'lesson', 'data-date': lesson.date, 'data-from': lesson.from, 'data-to': lesson.to,
                                'data-subject': lesson.subject, 'data-number': lesson.lessonNumber},
                            el('strong', {}, lesson.subject),
                            el('div', {class: 'meta'}, [lesson.teacher, lesson.room ? `sala ${lesson.room}` : null].filter(Boolean).join(' · ')))))));
        })))));
}

/**
 * Highlights today's lesson under way ("Teraz"), or during a break and before school the next one ("Następna"), and
 * names it above the table; a break says so and when it ends. Safe to call on any view: without a timetable it does nothing.
 */
export function markNow(container) {
    const lessons = [...container.querySelectorAll('.timetable .lesson')];
    const banner = container.querySelector('.now-lesson');
    if (!banner) {
        return;
    }
    const now = new Date();
    const today = isoDate(now);
    const time = `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}:${String(now.getSeconds()).padStart(2, '0')}`;
    const todays = lessons.filter(lesson => lesson.dataset.date === today)
        .sort((first, second) => first.dataset.from.localeCompare(second.dataset.from));
    const current = todays.find(lesson => lesson.dataset.from <= time && time < lesson.dataset.to);
    const next = current ? null : todays.find(lesson => lesson.dataset.from > time);
    // A break: a lesson today is already over and another is still to come
    const breakTime = next && todays.some(lesson => lesson.dataset.to <= time);
    lessons.forEach(lesson => {
        lesson.classList.toggle('current', lesson === current);
        lesson.classList.toggle('next', lesson === next);
    });
    const shown = current ?? next;
    banner.hidden = !shown;
    if (shown) {
        const upcoming = `Następna: ${shown.dataset.subject} · lekcja ${shown.dataset.number}`;
        replaceText(banner, current
            ? `Teraz: ${shown.dataset.subject} · lekcja ${shown.dataset.number}, do ${formatTime(shown.dataset.to)}`
            : breakTime
                ? `Przerwa do ${formatTime(shown.dataset.from)} · ${upcoming}`
                : `${upcoming}, od ${formatTime(shown.dataset.from)}`);
    }
}

/** On a narrow screen the week scrolls sideways: brings today's column into view, beside the lesson numbers. */
export function scrollToToday(view) {
    const scroller = view.querySelector('.table-scroll');
    const today = view.querySelector('.timetable thead th.today');
    const numbers = view.querySelector('.timetable thead th');
    if (scroller && today && numbers) {
        // After layout, and again once the web font has set the final column widths
        const scroll = () => {
            scroller.scrollLeft = today.offsetLeft - numbers.offsetWidth;
        };
        requestAnimationFrame(scroll);
        document.fonts?.ready.then(scroll);
    }
}

function replaceText(element, text) {
    if (element.textContent !== text) {
        element.textContent = text;
    }
}
