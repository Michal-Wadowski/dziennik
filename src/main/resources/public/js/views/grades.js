import {el, empty, formatDate, groupBy, showDetails} from '../dom.js';

const GOOD_FROM = 4;
const MID_FROM = 3;

export function render(items) {
    const grades = items.filter(item => item.type === 'SUBJECT_GRADE').map(item => item.data);
    const summaries = new Map(items.filter(item => item.type === 'SUBJECT_SUMMARY').map(item => [item.data.subject, item.data]));
    const subjects = [...new Set([...summaries.keys(), ...grades.map(grade => grade.subject)])].sort((first, second) => first.localeCompare(second, 'pl'));
    if (subjects.length === 0) {
        return empty('Brak ocen');
    }
    const bySubject = groupBy(grades, grade => grade.subject);
    return el('table', {class: 'grades'},
        el('thead', {}, el('tr', {},
            el('th', {}, 'Przedmiot'), el('th', {}, 'Okres 1'), el('th', {}, 'I'), el('th', {}, 'Okres 2'), el('th', {}, 'II'),
            el('th', {}, 'Roczna'))),
        el('tbody', {}, subjects.map(subject => {
            const subjectGrades = (bySubject.get(subject) ?? []).sort((first, second) => first.grade.date.localeCompare(second.grade.date));
            const summary = summaries.get(subject) ?? {};
            return el('tr', {},
                el('td', {}, subject),
                el('td', {}, chips(subjectGrades, 1)),
                el('td', {}, summary.firstPeriodGrade ?? ''),
                el('td', {}, chips(subjectGrades, 2)),
                el('td', {}, summary.secondPeriodGrade ?? ''),
                el('td', {}, summary.finalGrade ?? ''));
        })));
}

function chips(subjectGrades, period) {
    return subjectGrades
        .filter(({grade}) => grade.period === period)
        .map(({subject, grade}) => el('button', {
            class: `grade ${tone(grade.value)}${grade.formative ? ' formative' : ''}`,
            title: `${grade.category} · ${formatDate(grade.date)}`,
            onClick: () => showDetails(`${subject}: ${grade.value}`, [
                ['Kategoria', grade.category], ['Data', formatDate(grade.date)], ['Znaczenie', grade.description],
                ['Komentarz', grade.comment], ['Poprawia', grade.corrects], ['Nauczyciel', grade.teacher],
                ['Ocena kształtująca', grade.formative ? 'tak' : null]]),
        }, grade.value));
}

// Colour by the numeric part of grades like "5+" or "3-"; others ("+", "np") stay neutral
function tone(value) {
    const number = Number.parseInt(value, 10);
    if (Number.isNaN(number)) {
        return '';
    }
    return number >= GOOD_FROM ? 'good' : number >= MID_FROM ? 'mid' : 'bad';
}
