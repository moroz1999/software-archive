/** Where events and their compos live in the app. */
export const EVENTS_PATH = '/events';
export const EVENT_NEW_PATH = '/events/new';
/** The route pattern of an event's page; its parameter is `id`. */
export const EVENT_ROUTE = '/events/:id';
export const EVENT_EDIT_ROUTE = '/events/:id/edit';
/** The route patterns of the editing of a compo under its event; their parameters are `id` and `compoId`. */
export const COMPO_NEW_ROUTE = '/events/:id/compos/new';
export const COMPO_EDIT_ROUTE = '/events/:id/compos/:compoId/edit';

export function eventPath(id: string): string {
    return `/events/${id}`;
}

export function eventEditPath(id: string): string {
    return `/events/${id}/edit`;
}

export function compoNewPath(event: string): string {
    return `/events/${event}/compos/new`;
}

/** The anchor of a compo's section on the page of its event. */
export function compoAnchor(compo: string): string {
    return `compo-${compo}`;
}

/** A compo has no page of its own: it is its section on the page of its event. */
export function compoPath(event: string, compo: string): string {
    return `/events/${event}#${compoAnchor(compo)}`;
}

export function compoEditPath(event: string, compo: string): string {
    return `/events/${event}/compos/${compo}/edit`;
}
