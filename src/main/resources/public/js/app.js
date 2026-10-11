import {clearCache, fetchData} from './api.js';
import {currentMonth, el, formatMonth, replaceChildren, todayIso} from './dom.js';
import * as announcements from './views/announcements.js';
import * as attendance from './views/attendance.js';
import * as grades from './views/grades.js';
import * as inbox from './views/inbox.js';
import * as schedule from './views/schedule.js';
import * as timeline from './views/timeline.js';
import * as timetable from './views/timetable.js';

const ALL_MONTHS = 'all';
const LOCAL_DATE_TIME = new Intl.DateTimeFormat('pl-PL', {dateStyle: 'medium', timeStyle: 'short'});
const SCHOOL_YEAR_START_MONTH = 9;
const MONTHS_IN_SCHOOL_YEAR = 12;

/** Tabs in display order; "monthly" kinds are limited by the month select (API scope). */
const KINDS = [
    {kind: 'SCHEDULE', label: 'Terminarz', monthly: true},
    {kind: 'TIMETABLE', label: 'Plan lekcji'},
    {kind: 'EVENTS', label: 'Oś czasu', monthly: true},
    {kind: 'GRADES', label: 'Oceny'},
    {kind: 'ATTENDANCE', label: 'Frekwencja'},
    {kind: 'ANNOUNCEMENTS', label: 'Ogłoszenia', communication: true},
    {kind: 'INBOX', label: 'Wiadomości', communication: true},
];

const DEFAULT_STATE = {kind: 'SCHEDULE', month: currentMonth(), view: 'list', teachingOnly: true, allCommunication: false, week: null};

let state = readState();

// State lives in the URL hash, so reloading or bookmarking keeps the view
function readState() {
    const parameters = new URLSearchParams(location.hash.slice(1));
    return {
        kind: KINDS.some(entry => entry.kind === parameters.get('kind')) ? parameters.get('kind') : DEFAULT_STATE.kind,
        month: parameters.get('month') ?? DEFAULT_STATE.month,
        view: parameters.get('view') === 'calendar' ? 'calendar' : DEFAULT_STATE.view,
        teachingOnly: parameters.get('teachingOnly') !== 'false',
        allCommunication: parameters.get('allCommunication') === 'true',
        week: parameters.get('week'),
    };
}

function update(changes) {
    state = {...state, ...changes};
    // A calendar always shows one month
    if (state.view === 'calendar' && state.month === ALL_MONTHS) {
        state.month = currentMonth();
    }
    const parameters = new URLSearchParams(Object.entries(state).filter(([, value]) => value !== null).map(([name, value]) => [name, String(value)]));
    history.replaceState(null, '', `#${parameters}`);
    render();
}

/** Months of the school year around today (September to August), newest first. */
function schoolYearMonths() {
    const today = new Date();
    const startYear = today.getMonth() + 1 >= SCHOOL_YEAR_START_MONTH ? today.getFullYear() : today.getFullYear() - 1;
    return Array.from({length: MONTHS_IN_SCHOOL_YEAR}, (unused, offset) => {
        const month = new Date(startYear, SCHOOL_YEAR_START_MONTH - 1 + offset, 1);
        return `${month.getFullYear()}-${String(month.getMonth() + 1).padStart(2, '0')}`;
    }).reverse();
}

function renderTabs() {
    replaceChildren(document.getElementById('tabs'), KINDS.map(entry =>
        el('button', {'aria-current': entry.kind === state.kind ? 'page' : null, onClick: () => update({kind: entry.kind})}, entry.label)));
}

function renderFilters(kindInfo, items) {
    const controls = [];
    if (kindInfo.monthly) {
        const months = schoolYearMonths();
        const selectable = state.view === 'calendar' && kindInfo.kind === 'SCHEDULE' ? months : [ALL_MONTHS, ...months];
        controls.push(el('label', {}, 'Miesiąc',
            el('select', {onChange: event => update({month: event.target.value})},
                selectable.map(month => el('option', {value: month, selected: month === state.month},
                    month === ALL_MONTHS ? 'Wszystkie' : formatMonth(month))))));
    }
    if (kindInfo.kind === 'SCHEDULE') {
        controls.push(el('div', {class: 'segmented', role: 'group', 'aria-label': 'Widok'},
            ['list', 'calendar'].map(view => el('button', {'aria-pressed': String(state.view === view), onClick: () => update({view})},
                view === 'list' ? 'Lista' : 'Kalendarz'))));
    }
    if (kindInfo.kind === 'TIMETABLE') {
        const weeks = timetable.weeks(items);
        if (weeks.length > 0) {
            controls.push(el('label', {}, 'Tydzień',
                el('select', {onChange: event => update({week: event.target.value})},
                    weeks.map(week => el('option', {value: week, selected: week === selectedWeek(items)}, timetable.weekLabel(week))))));
        }
    }
    controls.push(el('label', {title: 'Tylko wpisy nauczycieli, którzy uczą (wg planu lekcji); ukrywa m.in. ogłoszenia szkoły i oceny okresowe'},
        el('input', {type: 'checkbox', checked: state.teachingOnly, onChange: event => update({teachingOnly: event.target.checked})}),
        'Tylko nauczyciele ucznia'));
    if (kindInfo.communication && state.teachingOnly) {
        controls.push(el('label', {},
            el('input', {type: 'checkbox', checked: state.allCommunication, onChange: event => update({allCommunication: event.target.checked})}),
            'Wszystkie wiadomości i ogłoszenia'));
    }
    replaceChildren(document.getElementById('filters'), controls);
}

function selectedWeek(items) {
    const weeks = timetable.weeks(items);
    return weeks.includes(state.week) ? state.week : timetable.weekContaining(weeks, todayIso()) ?? weeks[0];
}

function renderKind(kind, items) {
    switch (kind) {
        case 'SCHEDULE':
            return state.view === 'calendar' ? schedule.renderCalendar(items, state.month) : schedule.renderList(items);
        case 'TIMETABLE':
            return timetable.render(items, selectedWeek(items));
        case 'EVENTS':
            return timeline.render(items);
        case 'GRADES':
            return grades.render(items);
        case 'ATTENDANCE':
            return attendance.render(items);
        case 'ANNOUNCEMENTS':
            return announcements.render(items);
        default:
            return inbox.render(items);
    }
}

function renderStatus(data) {
    const items = Object.values(data).flat();
    const lastUpdate = items.map(item => item.updatedAt).sort().at(-1);
    replaceChildren(document.getElementById('status'),
        lastUpdate ? `Ostatnia zmiana danych: ${LOCAL_DATE_TIME.format(new Date(lastUpdate))} · ` : null,
        el('a', {href: '#', onClick: event => {
            event.preventDefault();
            clearCache();
            render();
        }}, 'Odśwież'));
}

let renderCount = 0;

async function render() {
    const current = ++renderCount;
    const kindInfo = KINDS.find(entry => entry.kind === state.kind);
    renderTabs();
    const content = document.getElementById('content');
    try {
        const data = await fetchData({
            teachingOnly: state.teachingOnly,
            allCommunication: state.allCommunication,
            month: kindInfo.monthly && state.month !== ALL_MONTHS ? state.month : null,
        });
        // A newer render started while this one was loading
        if (current !== renderCount) {
            return;
        }
        const items = data[state.kind] ?? [];
        renderFilters(kindInfo, items);
        replaceChildren(content, renderKind(state.kind, items));
        renderStatus(data);
    } catch (error) {
        if (current === renderCount) {
            renderFilters(kindInfo, []);
            replaceChildren(content, el('p', {class: 'error'}, `Nie udało się pobrać danych: ${error.message}`));
        }
    }
}

window.addEventListener('hashchange', () => {
    state = readState();
    render();
});

render();
