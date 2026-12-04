import {TextSkeleton} from '../skeleton';
import styles from './Breadcrumbs.module.css';

/** The way down to the page while what it names loads. */
export function BreadcrumbsSkeleton() {
    return (
        <div className={styles.trail} aria-hidden="true" data-testid="breadcrumbs-skeleton">
            <TextSkeleton variant="inherit"/>
        </div>
    );
}
