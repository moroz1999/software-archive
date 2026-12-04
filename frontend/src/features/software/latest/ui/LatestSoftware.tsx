import {type SoftwareCardComponent, SoftwareCardSkeleton, softwarePath} from '@/entities/software';
import {CardGrid} from '@/shared/ui/card-grid';
import {LoadingState} from '@/shared/ui/loading-state';
import {Text} from '@/shared/ui/typography';
import {useLatestSoftware} from '../model/latest-software-context';
import {useSkeleton} from '@/shared/lib/loading';

/** As many as the latest software is (docs/data-loading.md). */
const SKELETON_CARDS = Array.from({length: 12}, (_, index) => index);

/** The latest software as cards, newest first, inside a LatestSoftwareProvider. */
export interface LatestSoftwareProps {
    readonly Card: SoftwareCardComponent;
}

export function LatestSoftware({Card}: LatestSoftwareProps) {
    const {t} = useTranslation();
    const query = useLatestSoftware();
    const skeleton = useSkeleton(query);

    if (skeleton || query.isPending) {
        return (
            <div data-testid="latest-software-skeleton">
                <CardGrid>
                    {SKELETON_CARDS.map((card) => <li key={card}><SoftwareCardSkeleton/></li>)}
                </CardGrid>
            </div>
        );
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (query.data.content.length === 0) {
        return <Text tone="muted">{t('empty.software')}</Text>;
    }
    return (
        <LoadingState loading={query.isRefetching}>
            <CardGrid>
                {query.data.content.map((software) => (
                    <li key={software.id}>
                        <Card software={software} href={softwarePath(software.id)}/>
                    </li>
                ))}
            </CardGrid>
        </LoadingState>
    );
}
import {useTranslation} from 'react-i18next';
