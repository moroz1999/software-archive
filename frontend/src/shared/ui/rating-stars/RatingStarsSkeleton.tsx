import {Skeleton} from '../skeleton';
import styles from './RatingStarsSkeleton.module.css';

/** The medium stars while the rating loads. */
export function RatingStarsSkeleton() {
    return <Skeleton className={styles.bone}/>;
}
