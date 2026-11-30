import {type ReactNode, useEffect, useId, useRef} from 'react';
import {createPortal} from 'react-dom';
import {useTranslation} from 'react-i18next';
import {Button} from '../button';
import {CloseIcon} from '../icon';
import {Inline} from '../inline';
import {Heading} from '../typography';
import {classNames} from '@/shared/lib/class-names';
import styles from './Drawer.module.css';

export interface DrawerProps {
    readonly open: boolean;
    readonly title: string;
    readonly onClose: () => void;
    readonly children: ReactNode;
    /** Controls beside the title. */
    readonly header?: ReactNode;
    /** What stays at the bottom while the body scrolls. */
    readonly footer?: ReactNode;
    /** The edge of the window it stands at: the end by default, the start for the menu of the app. */
    readonly side?: 'start' | 'end';
    /** Over a backdrop, holding the focus: the page waits until it is closed, by the backdrop or by Escape anywhere. */
    readonly modal?: boolean;
}

/**
 * A panel at an edge of the window, over the page. By default it is not modal: the page stays usable, the focus stays
 * where the user puts it, and it closes by its cross and by Escape pressed inside it. A modal one dims the page, takes
 * the focus and closes by its cross, by the backdrop and by Escape anywhere.
 */
export function Drawer({open, title, onClose, children, header, footer, side = 'end', modal = false}: DrawerProps) {
    const {t} = useTranslation();
    const titleId = useId();
    const ref = useRef<HTMLDivElement>(null);
    const backdrop = useRef<HTMLDivElement>(null);

    useEffect(() => {
        if (!open) {
            return undefined;
        }
        if (modal) {
            ref.current?.focus();
        }
        const onKeyDown = (event: KeyboardEvent) => {
            const inside = event.target instanceof Node && ref.current?.contains(event.target) === true;
            if (event.key === 'Escape' && (modal || inside)) {
                onClose();
            }
        };
        document.addEventListener('keydown', onKeyDown);
        return () => {
            document.removeEventListener('keydown', onKeyDown);
        };
    }, [open, onClose, modal]);

    // A click on the backdrop closes a modal drawer; the keyboard closes it by Escape.
    useEffect(() => {
        const element = backdrop.current;
        if (!open || element === null) {
            return undefined;
        }
        element.addEventListener('click', onClose);
        return () => {
            element.removeEventListener('click', onClose);
        };
    }, [open, modal, onClose]);

    if (!open) {
        return null;
    }
    const drawer = (
        <div
            ref={ref}
            role="dialog"
            aria-labelledby={titleId}
            aria-modal={modal ? true : undefined}
            tabIndex={modal ? -1 : undefined}
            className={classNames(styles.drawer, side === 'start' ? styles.start : styles.end)}
        >
            <div className={styles.header}>
                <Inline gap="sm" align="center" justify="between">
                    <Heading level={2} variant="title" id={titleId}>{title}</Heading>
                    <Inline gap="xs" align="center">
                        {header}
                        <Button color="transparent" size="sm" square ariaLabel={t('actions.close')} onClick={onClose}>
                            <CloseIcon/>
                        </Button>
                    </Inline>
                </Inline>
            </div>
            <div className={styles.body}>{children}</div>
            {footer !== undefined && <div className={styles.footer}>{footer}</div>}
        </div>
    );
    return createPortal(
        modal ? (
            <>
                <div ref={backdrop} data-testid="drawer-backdrop" className={styles.backdrop}/>
                {drawer}
            </>
        ) : drawer,
        document.body,
    );
}
