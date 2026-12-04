import {useTranslation} from 'react-i18next';
import {MOBILE_QUERY, useMediaQuery} from '@/shared/lib/screen';
import {ButtonSkeleton} from '@/shared/ui/button';
import {CardGrid} from '@/shared/ui/card-grid';
import {Inline} from '@/shared/ui/inline';
import {Skeleton, TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {Table, TableBody, TableCell, TableRow} from '@/shared/ui/table';
import {ReleaseCardSkeleton} from './ReleaseCardSkeleton';
import {ReleaseHeader} from './ReleaseHeader';
import styles from './SoftwareReleasesSkeleton.module.css';

/** About as many as software has (docs/data-loading.md). */
const RELEASES = [1, 2] as const;

export interface SoftwareReleasesSkeletonProps {
    readonly withActions: boolean;
}

/** Loading placeholder shaped like the releases: the bar, then the table, or cards on a phone. */
export function SoftwareReleasesSkeleton({withActions}: SoftwareReleasesSkeletonProps) {
    const {t} = useTranslation();
    const phone = useMediaQuery(MOBILE_QUERY);
    return (
        <div data-testid="software-releases-skeleton" aria-hidden="true">
            {phone
                ? (
                    <CardGrid>
                        {RELEASES.map((release) => <li key={release}><ReleaseCardSkeleton><TextSkeleton width="sm"/><TextSkeleton/><ArchiveBones/></ReleaseCardSkeleton></li>)}
                    </CardGrid>
                )
                : (
                    <Stack gap="md">
                        <Inline gap="md" justify="end">
                            <Skeleton className={styles.toggle}/>
                        </Inline>
                        <Table label={t('release.releases')}>
                            <ReleaseHeader withActions={withActions} loading/>
                            <TableBody>
                                {RELEASES.map((release) => (
                                    <TableRow key={release}>
                                        <TableCell><TextSkeleton/></TableCell>
                                        <TableCell align="center"><TextSkeleton variant="inherit" width="sm"/></TableCell>
                                        <TableCell align="center"><TextSkeleton variant="inherit" width="xs"/></TableCell>
                                        <TableCell><TextSkeleton variant="inherit" width="xs"/></TableCell>
                                        <TableCell><TextSkeleton width="sm"/></TableCell>
                                        <TableCell><TextSkeleton variant="inherit" width="sm"/></TableCell>
                                        <TableCell><ArchiveBones/></TableCell>
                                        {withActions && <TableCell/>}
                                    </TableRow>
                                ))}
                            </TableBody>
                        </Table>
                    </Stack>
                )}
        </div>
    );
}

/** Playing the release and downloading its archive. */
function ArchiveBones() {
    return <Inline gap="sm"><ButtonSkeleton/><ButtonSkeleton/></Inline>;
}
