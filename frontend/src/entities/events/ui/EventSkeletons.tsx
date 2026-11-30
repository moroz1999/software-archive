import {Skeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import styles from './EventSkeletons.module.css';

const ROWS = [1, 2, 3, 4, 5, 6] as const;

/** Loading placeholder shaped like a table of events, compos or results: its rows. */
export function EventTableSkeleton() {
    return <Stack gap="sm">{ROWS.map((row) => <Skeleton key={row} className={styles.row}/>)}</Stack>;
}

/** Loading placeholder of a page title. */
export function EventTitleSkeleton() {
    return <Skeleton className={styles.title}/>;
}

/** Loading placeholder shaped like the header of an event or a compo: a few labelled lines. */
export function EventHeaderSkeleton() {
    return (
        <Stack gap="lg">
            {[1, 2, 3].map((section) => (
                <Stack key={section} gap="xs">
                    <Skeleton className={styles.label}/>
                    <Skeleton className={styles.line}/>
                </Stack>
            ))}
        </Stack>
    );
}

/** Loading placeholder shaped like the form of an event or a compo. */
export function EventFormSkeleton() {
    return (
        <Stack gap="lg" className={styles.form}>
            {[1, 2, 3, 4].map((field) => (
                <Stack key={field} gap="xs">
                    <Skeleton className={styles.label}/>
                    <Skeleton className={styles.input}/>
                </Stack>
            ))}
        </Stack>
    );
}
