import {fetchMessage} from '../api.js';
import {el, empty, formatDateTime, showDetails} from '../dom.js';
import {icon} from '../icons.js';

export function render(items) {
    if (items.length === 0) {
        return empty('Brak wiadomości');
    }
    const messages = items.map(item => item.data).sort((first, second) => second.sentAt.localeCompare(first.sentAt));
    return el('div', {}, messages.map(message => el('article', {class: `card${message.readAt ? '' : ' unread'}`},
        el('div', {class: 'meta'},
            message.readAt ? null : el('span', {class: 'unread-dot', title: 'Nieprzeczytana'}, '● '),
            `${message.sender} · ${formatDateTime(message.sentAt)}`,
            message.hasAttachments ? [' · ', el('span', {class: 'attachment'}, icon('paperclip'), 'załącznik')] : null),
        el('h3', {}, message.topic),
        el('div', {class: 'text'}, message.preview),
        el('button', {class: 'open-message', onClick: event => open(message, event.currentTarget)},
            message.readAt ? 'Pokaż całą wiadomość' : 'Pokaż całą wiadomość (w Librusie zostanie oznaczona jako przeczytana)'))));
}

async function open(summary, button) {
    const label = button.textContent;
    button.disabled = true;
    button.textContent = 'Ładowanie…';
    try {
        const message = await fetchMessage(summary.id);
        showDetails(message.topic, [
            ['Od', message.senderGroup ? `${message.sender} (${message.senderGroup})` : message.sender],
            ['Wysłano', formatDateTime(message.sentAt)],
            ['Treść', message.content],
            // Empty lists are left out of the JSON by the server
            ['Załączniki', (message.attachments ?? []).map(attachment => attachment.filename).join('\n') || null],
            ['Uwaga', message.attachmentInfo]]);
    } catch (error) {
        showDetails(summary.topic, [['Błąd', `Nie udało się pobrać wiadomości: ${error.message}`]]);
    } finally {
        button.disabled = false;
        button.textContent = label;
    }
}
