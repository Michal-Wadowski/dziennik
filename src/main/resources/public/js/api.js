// Access to the dziennik API. URLs are relative, so the app also works behind a path prefix (e.g. nginx /dziennik/).

const cache = new Map();

/**
 * All kinds of data, keyed by kind (SCHEDULE, TIMETABLE, ...).
 * @param teachingOnly     only items of teachers who teach the student
 * @param allCommunication inbox and announcements in full (only with teachingOnly)
 * @param month            "2026-10" limits the schedule and timeline to that month; null for all
 */
export async function fetchData({teachingOnly, allCommunication, month}) {
    const parameters = new URLSearchParams();
    if (teachingOnly && allCommunication) {
        parameters.set('allCommunication', 'true');
    }
    if (month) {
        parameters.set('scope', month);
    }
    const query = parameters.toString();
    const url = (teachingOnly ? 'api/data/teaching' : 'api/data') + (query ? `?${query}` : '');
    if (!cache.has(url)) {
        cache.set(url, load(url).catch(error => {
            cache.delete(url);
            throw error;
        }));
    }
    return cache.get(url);
}

async function load(url) {
    const response = await fetch(url, {headers: {Accept: 'application/json'}});
    if (!response.ok) {
        throw new Error(`${response.status} ${response.statusText}`);
    }
    return response.json();
}

export function clearCache() {
    cache.clear();
}

/**
 * Reads Librus now (a few seconds) and returns when it was last read, or null where sync is off (local development).
 */
export async function syncNow() {
    const response = await fetch('api/sync', {method: 'POST', headers: {Accept: 'application/json'}});
    if (response.status === 404) {
        return null;
    }
    if (!response.ok) {
        throw new Error(`${response.status} ${response.statusText}`);
    }
    return (await response.json()).lastSyncAt ?? null;
}

/** When Librus was last read, or null before the first sync or where sync is off. */
export async function fetchLastSync() {
    try {
        return (await load('api/sync')).lastSyncAt ?? null;
    } catch {
        return null;
    }
}

/** Full message, fetched from Librus on request; may mark an unread message as read there. */
export async function fetchMessage(id) {
    return load(`api/messages/${encodeURIComponent(id)}`);
}
