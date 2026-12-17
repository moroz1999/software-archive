import {classNames} from '@/shared/lib/class-names';
import styles from './Preformatted.module.css';

export interface PreformattedProps {
    /** The text, shown as it is: every space and line break kept. */
    readonly children: string;
    /** External contour only; see docs/styles.md. */
    readonly className?: string;
}

/** Fixed-width text kept as it is written, scrolling sideways on its own when a line is wider than its place. */
export function Preformatted({children, className}: PreformattedProps) {
    return <pre className={classNames(styles.preformatted, className)}>{children}</pre>;
}
