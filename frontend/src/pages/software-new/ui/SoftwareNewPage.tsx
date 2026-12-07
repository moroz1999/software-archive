import {useNavigate} from 'react-router';
import {useTranslation} from 'react-i18next';
import {SOFTWARE_LIST_PATH, SoftwareForm, softwarePath} from '@/entities/software';
import {CreateSoftwareProvider} from '@/features/software/create';
import {SoftwareCategoriesField} from '@/widgets/software-editor';
import {Button} from '@/shared/ui/button';
import {PageLayout} from '@/shared/ui/page-layout';

export function SoftwareNewPage() {
    const navigate = useNavigate();
    const {t} = useTranslation();
    return (
        <PageLayout title={t('actions.addSoftware')}>
            <CreateSoftwareProvider onCreated={(id) => {
                void navigate(softwarePath(id));
            }}>
                <SoftwareForm
                    submitLabel={t('actions.addSoftware')}
                    actions={<Button href={SOFTWARE_LIST_PATH} color="secondary">{t('actions.cancel')}</Button>}
                    categories={<SoftwareCategoriesField/>}
                />
            </CreateSoftwareProvider>
        </PageLayout>
    );
}
