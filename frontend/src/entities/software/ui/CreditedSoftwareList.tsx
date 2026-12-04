import {useId} from 'react';
import {useTranslation} from 'react-i18next';
import {useSkeleton} from '@/shared/lib/loading';
import {useInViewport} from '@/shared/lib/screen';
import {CardGrid} from '@/shared/ui/card-grid';
import {Stack} from '@/shared/ui/stack';
import {Heading} from '@/shared/ui/typography';
import {softwarePath} from '../config/paths';
import type {CreditedOwner} from '../model/credited-software';
import {useCreditedSoftware} from '../model/credited-software-context';
import {CreditedSoftwareProvider} from '../model/CreditedSoftwareProvider';
import {CreditedSoftwareSkeleton} from './CreditedSkeletons';
import {OwnCreditLine} from './OwnCreditLine';
import type {SoftwareCardComponent} from './SoftwareCardLayout';

export interface CreditedSoftwareListProps {
    readonly owner: CreditedOwner;
    readonly Card: SoftwareCardComponent;
}

/**
 * The software a person or a group is credited on, as cards with their roles on each: low on their page, so asked
 * for once it comes into view (docs/data-loading.md). Left out when there is none.
 */
export function CreditedSoftwareList({owner, Card}: CreditedSoftwareListProps) {
    const [ref, visible] = useInViewport();
    return (
        <div ref={ref}>
            <CreditedSoftwareProvider owner={owner} enabled={visible}>
                <Cards Card={Card}/>
            </CreditedSoftwareProvider>
        </div>
    );
}

function Cards({Card}: Pick<CreditedSoftwareListProps, 'Card'>) {
    const {t} = useTranslation();
    const query = useCreditedSoftware();
    const skeleton = useSkeleton(query);
    const headingId = useId();

    if (skeleton || query.isPending) {
        return <CreditedSoftwareSkeleton/>;
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (query.data.length === 0) {
        return null;
    }
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="md">
                <Heading level={2} variant="title" id={headingId}>{t('software.software')}</Heading>
                <CardGrid>
                    {query.data.map((software) => (
                        <li key={software.id}>
                            <Card software={software} href={softwarePath(software.id)}>
                                {software.credits.map((credit, index) => <OwnCreditLine key={index} credit={credit}/>)}
                            </Card>
                        </li>
                    ))}
                </CardGrid>
            </Stack>
        </section>
    );
}
