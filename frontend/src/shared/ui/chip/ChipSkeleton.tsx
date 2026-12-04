import {Skeleton} from '../skeleton';
import styles from './ChipSkeleton.module.css';

/** A chip with a short label while it loads. */
export function ChipSkeleton() {
    return <Skeleton className={styles.bone}/>;
}
