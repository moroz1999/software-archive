import {useTranslation} from 'react-i18next';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {TableSkeleton} from '@/shared/ui/table';

/** About as many files as an archive holds, itself the first. */
const FILES = 3;

/** The files of the archive of a release while they load: the heading, the count and the table of name, size and type. */
export function ReleaseFilesSkeleton() {
    const {t} = useTranslation();
    return (
        // A stand-in, not the table: assistive technology meets the table once it is there.
        <div aria-hidden="true">
            <Stack gap="xs">
                <TextSkeleton variant="label" width="sm"/>
                <TextSkeleton variant="bodySm" width="xs"/>
                <TableSkeleton label={t('release.fileStructure')} columns={3} rows={FILES} action={<TextSkeleton variant="inherit" width="sm"/>}/>
            </Stack>
        </div>
    );
}
