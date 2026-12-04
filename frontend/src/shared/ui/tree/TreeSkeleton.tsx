import {TextSkeleton} from '../skeleton';
import styles from './Tree.module.css';

export interface TreeSkeletonProps {
    readonly rows: number;
}

/** A folded tree while it loads: rows of the same height with a bone each. */
export function TreeSkeleton({rows}: TreeSkeletonProps) {
    return (
        <ul className={styles.list} aria-hidden="true">
            {Array.from({length: rows}, (_, row) => (
                <li key={row} className={styles.row}>
                    <span className={styles.spacer}/>
                    <TextSkeleton/>
                </li>
            ))}
        </ul>
    );
}
