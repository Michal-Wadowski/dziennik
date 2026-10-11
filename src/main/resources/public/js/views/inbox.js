import {el, empty, formatDateTime} from '../dom.js';

export function render(items) {
    if (items.length === 0) {
        return empty('Brak wiadomości');
    }
    const messages = items.map(item => item.data).sort((first, second) => second.sentAt.localeCompare(first.sentAt));
    return el('div', {},
        el('p', {class: 'meta'}, 'Podgląd wiadomości — pełną treść otworzysz w Librusie. Aplikacja nie otwiera wiadomości, więc nie oznacza ich jako przeczytanych.'),
        messages.map(message => el('article', {class: `card${message.readAt ? '' : ' unread'}`},
            el('div', {class: 'meta'},
                message.readAt ? null : el('span', {class: 'unread-dot', title: 'Nieprzeczytana'}, '● '),
                `${message.sender} · ${formatDateTime(message.sentAt)}`,
                message.hasAttachments ? ' · 📎 załącznik' : null),
            el('h3', {}, message.topic),
            el('div', {class: 'text'}, message.preview))));
}
