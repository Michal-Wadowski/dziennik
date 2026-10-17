import {clearCache, fetchData, fetchLastSync, syncNow} from './api.js';
import {currentMonth, el, formatMonth, replaceChildren, todayIso} from './dom.js';
import * as announcements from './views/announcements.js';
import * as attendance from './views/attendance.js';
import * as grades from './views/grades.js';
import * as inbox from './views/inbox.js';
import * as schedule from './views/schedule.js';
import * as timeline from './views/timeline.js';
import * as timetable from './views/timetable.js';
import {icon} from './icons.js';
import {filterItems, isActive} from './search.js';

const ALL_MONTHS = 'all';
const SEARCH_DELAY_MS = 200;
const NOW_CHECK_MS = 30 * 1000;
const LOCAL_DATE_TIME = new Intl.DateTimeFormat('pl-PL', {dateStyle: 'medium', timeStyle: 'short'});
const SCHOOL_YEAR_START_MONTH = 9;
const MONTHS_IN_SCHOOL_YEAR = 12;

/** Tabs in display order; "monthly" kinds are limited by the month select (API scope). */
const KINDS = [
    {kind: 'SCHEDULE', label: 'Terminarz', icon: 'calendar', monthly: true},
    {kind: 'TIMETABLE', label: 'Plan lekcji', icon: 'timetable'},
    {kind: 'EVENTS', label: 'Oś czasu', icon: 'history', monthly: true},
    {kind: 'GRADES', label: 'Oceny', icon: 'star'},
    {kind: 'ATTENDANCE', label: 'Frekwencja', icon: 'attendance'},
    {kind: 'ANNOUNCEMENTS', label: 'Ogłoszenia', icon: 'megaphone', communication: true},
    {kind: 'INBOX', label: 'Wiadomości', icon: 'mail', communication: true},
];

const DEFAULT_STATE = {kind: 'SCHEDULE', month: currentMonth(), view: 'list', teachingOnly: true, allCommunication: false, week: null,
    query: '', showPast: false};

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
        query: parameters.get('query') ?? DEFAULT_STATE.query,
        showPast: parameters.get('showPast') === 'true',
    };
}

function update(changes) {
    state = {...state, ...changes};
    // A calendar always shows one month
    if (state.view === 'calendar' && state.month === ALL_MONTHS) {
        state.month = currentMonth();
    }
    const parameters = new URLSearchParams(Object.entries(state).filter(([, value]) => value !== null && value !== '')
        .map(([name, value]) => [name, String(value)]));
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
        el('button', {'aria-current': entry.kind === state.kind ? 'page' : null, onClick: () => update({kind: entry.kind})},
            icon(entry.icon), entry.label)));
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
    if (hidesPast(kindInfo.kind)) {
        controls.push(el('label', {},
            el('input', {type: 'checkbox', checked: state.showPast, onChange: event => update({showPast: event.target.checked})}),
            'Pokaż minione'));
    }
    if (kindInfo.kind === 'TIMETABLE') {
        const weeks = timetable.weeks(items);
        if (weeks.length > 0) {
            controls.push(el('label', {}, 'Tydzień',
                el('select', {onChange: event => update({week: event.target.value})},
                    weeks.map(week => el('option', {value: week, selected: week === selectedWeek(items)}, timetable.weekLabel(week))))));
        }
    }
    if (kindInfo.communication) {
        // One choice of senders for messages and announcements, kept apart from the other tabs' switch
        controls.push(el('div', {class: 'segmented', role: 'group', 'aria-label': 'Nadawcy'},
            [false, true].map(all => el('button', {'aria-pressed': String(state.allCommunication === all),
                    onClick: () => update({allCommunication: all})},
                all ? 'Wszyscy nadawcy' : 'Nauczyciele ucznia'))));
    } else {
        controls.push(el('label', {title: 'Tylko wpisy nauczycieli, którzy uczą (wg planu lekcji); ukrywa m.in. oceny okresowe'},
            el('input', {type: 'checkbox', checked: state.teachingOnly, onChange: event => update({teachingOnly: event.target.checked})}),
            'Tylko nauczyciele ucznia'));
    }
    replaceChildren(document.getElementById('filters'), controls);
}

// Messages and announcements follow their own sender choice, every other tab the "teachers only" switch
function teachingOnly(kindInfo) {
    return kindInfo.communication ? !state.allCommunication : state.teachingOnly;
}

// The schedule list starts at today unless past entries are asked for; the calendar always shows whole months
function hidesPast(kind) {
    return kind === 'SCHEDULE' && state.view === 'list';
}

function selectedWeek(items) {
    const weeks = timetable.weeks(items);
    return weeks.includes(state.week) ? state.week : timetable.weekContaining(weeks, todayIso()) ?? weeks[0];
}

function renderKind(kind, items, allItems) {
    switch (kind) {
        case 'SCHEDULE':
            return state.view === 'calendar' ? schedule.renderCalendar(items, state.month) : schedule.renderList(items);
        case 'TIMETABLE':
            return timetable.render(items, selectedWeek(allItems));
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

// "Odśwież" reads Librus, not just the copy on the server: the status says when Librus was last read, apart from when
// anything in it last changed, which can be days ago with nothing new.
const sync = {lastSyncAt: null, running: false, error: null};

async function refresh() {
    if (sync.running) {
        return;
    }
    sync.running = true;
    sync.error = null;
    render();
    try {
        sync.lastSyncAt = await syncNow() ?? sync.lastSyncAt;
    } catch (error) {
        sync.error = error.message;
    } finally {
        sync.running = false;
        clearCache();
        render();
    }
}

function renderStatus(data, shown, total) {
    const items = Object.values(data).flat();
    const lastUpdate = items.map(item => item.updatedAt).sort().at(-1);
    replaceChildren(document.getElementById('status'),
        isActive(state.query) ? `Pasuje ${shown} z ${total} · ` : null,
        sync.lastSyncAt ? `Sprawdzono w Librusie: ${LOCAL_DATE_TIME.format(new Date(sync.lastSyncAt))} · ` : null,
        lastUpdate ? `Ostatnia zmiana danych: ${LOCAL_DATE_TIME.format(new Date(lastUpdate))} · ` : null,
        sync.error ? el('span', {class: 'status-error'}, `Odświeżanie nie powiodło się: ${sync.error} · `) : null,
        sync.running ? 'Odświeżam…' : el('a', {href: '#', class: 'refresh', onClick: event => {
            event.preventDefault();
            refresh();
        }}, icon('refresh'), 'Odśwież'));
}

let renderCount = 0;

async function render() {
    const current = ++renderCount;
    const kindInfo = KINDS.find(entry => entry.kind === state.kind);
    renderTabs();
    const content = document.getElementById('content');
    try {
        const data = await fetchData({
            teachingOnly: teachingOnly(kindInfo),
            allCommunication: false,
            month: kindInfo.monthly && state.month !== ALL_MONTHS ? state.month : null,
        });
        // A newer render started while this one was loading
        if (current !== renderCount) {
            return;
        }
        const all = data[state.kind] ?? [];
        // Past entries are dropped before the search, so its count covers only what can be shown
        const items = hidesPast(state.kind) && !state.showPast ? all.filter(item => item.data.date >= todayIso()) : all;
        const matching = filterItems(items, state.query);
        // Filter controls use all items, so e.g. a week never disappears from the select because of the search
        renderFilters(kindInfo, all);
        // Wide tables scroll inside this frame instead of the whole page
        const view = el('div', {class: 'view'}, renderKind(state.kind, matching, all));
        replaceChildren(content, view);
        timetable.markNow(content);
        timetable.scrollToToday(view);
        renderStatus(data, matching.length, items.length);
    } catch (error) {
        if (current === renderCount) {
            renderFilters(kindInfo, []);
            replaceChildren(content, el('p', {class: 'error'}, `Nie udało się pobrać danych: ${error.message}`));
        }
    }
}

window.addEventListener('hashchange', () => {
    state = readState();
    search.value = state.query;
    searchClear.hidden = !search.value;
    render();
});

const search = document.getElementById('search');
const searchClear = document.getElementById('search-clear');
search.value = state.query;
searchClear.hidden = !search.value;
let searchTimer;
search.addEventListener('input', () => {
    searchClear.hidden = !search.value;
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => update({query: search.value.trim()}), SEARCH_DELAY_MS);
});
searchClear.addEventListener('click', () => {
    clearTimeout(searchTimer);
    search.value = '';
    searchClear.hidden = true;
    search.focus();
    update({query: ''});
});

// The current lesson moves on by itself; marked in place, so a scrolled timetable stays where it is
setInterval(() => timetable.markNow(document.getElementById('content')), NOW_CHECK_MS);
// A phone freezes timers in a background tab: catch up the moment the page is seen again
document.addEventListener('visibilitychange', () => {
    if (!document.hidden) {
        timetable.markNow(document.getElementById('content'));
    }
});

render();

fetchLastSync().then(lastSyncAt => {
    sync.lastSyncAt = lastSyncAt;
    render();
});
