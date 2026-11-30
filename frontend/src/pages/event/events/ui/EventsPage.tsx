import {useTranslation} from 'react-i18next';
import {EVENT_NEW_PATH} from '@/entities/events';
import {useAbility} from '@/entities/users';
import {EventCatalog, EventCatalogProvider} from '@/features/event/catalog';
import {Button} from '@/shared/ui/button';
import {PageLayout} from '@/shared/ui/page-layout';

export function EventsPage() {
    const {t} = useTranslation();
    const keepsEvents = useAbility('keep-events');
    return (
        <PageLayout title={t('pages.events')} actions={keepsEvents && <Button href={EVENT_NEW_PATH}>{t('events.addEvent')}</Button>}>
            <EventCatalogProvider>
                <EventCatalog/>
            </EventCatalogProvider>
        </PageLayout>
    );
}
