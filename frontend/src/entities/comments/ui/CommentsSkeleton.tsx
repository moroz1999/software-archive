import {Panel} from '@/shared/ui/panel';
import {Skeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import styles from './CommentsSkeleton.module.css';

/** Comments while they load: panels with a name and two lines of text. */
export function CommentsSkeleton() {
    return (
        <div data-testid="comments-skeleton">
            <Stack gap="lg">
                {[1, 2, 3].map((n) => (
                    <Panel key={n} radius="lg" padding="lg">
                        <Stack gap="md">
                            <Skeleton className={styles.name}/>
                            <Skeleton className={styles.line}/>
                            <Skeleton className={styles.shortLine}/>
                        </Stack>
                    </Panel>
                ))}
            </Stack>
        </div>
    );
}
