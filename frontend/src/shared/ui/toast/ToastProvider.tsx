import {type ReactNode, useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState} from 'react';
import {createPortal} from 'react-dom';
import {classNames} from '@/shared/lib/class-names';
import {ToastContext, type Toasts} from './toast-context';
import styles from './Toast.module.css';

/** How long a message is told. */
const SHOWN_MS = 4000;

interface Toast {
    readonly id: number;
    readonly message: string;
    readonly tone: 'info' | 'error';
}

export interface ToastProviderProps {
    readonly children: ReactNode;
}

/**
 * Tells short messages at the foot of the screen, the newest last, each for a few seconds. They are a manual popover in
 * the top layer, raised anew with every message, so they stand above any window and a full screen opened before.
 */
export function ToastProvider({children}: ToastProviderProps) {
    const [toasts, setToasts] = useState<readonly Toast[]>([]);
    const next = useRef(0);
    const timers = useRef(new Set<ReturnType<typeof setTimeout>>());
    const region = useRef<HTMLDivElement>(null);

    const show = useCallback((message: string, tone?: 'error') => {
        next.current += 1;
        const id = next.current;
        setToasts((shown) => [...shown, {id, message, tone: tone ?? 'info'}]);
        const timer = setTimeout(() => {
            timers.current.delete(timer);
            setToasts((shown) => shown.filter((toast) => toast.id !== id));
        }, SHOWN_MS);
        timers.current.add(timer);
    }, []);

    useEffect(() => {
        const pending = timers.current;
        return () => {
            pending.forEach(clearTimeout);
        };
    }, []);

    const newest = toasts.at(-1)?.id;
    useLayoutEffect(() => {
        const element = region.current;
        if (newest === undefined || element === null) {
            return;
        }
        if (element.matches(':popover-open')) {
            element.hidePopover();
        }
        element.showPopover();
    }, [newest]);

    const value = useMemo<Toasts>(() => ({show}), [show]);

    return (
        <ToastContext value={value}>
            {children}
            {toasts.length > 0 && createPortal(
                <div ref={region} popover="manual" className={styles.region}>
                    {toasts.map((toast) => (
                        <div key={toast.id} role={toast.tone === 'error' ? 'alert' : 'status'} className={classNames(styles.toast, toast.tone === 'error' && styles.error)}>
                            {toast.message}
                        </div>
                    ))}
                </div>,
                document.body,
            )}
        </ToastContext>
    );
}
