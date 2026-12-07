import {createRequiredContext} from '@/shared/lib/context';

export interface Toasts {
    /** Tells the message for a while; an error is announced at once, anything else when the reader is free. */
    readonly show: (message: string, tone?: 'error') => void;
}

/** The short messages of the page, for components inside a ToastProvider. */
export const [ToastContext, useToast] = createRequiredContext<Toasts>('Toast');
