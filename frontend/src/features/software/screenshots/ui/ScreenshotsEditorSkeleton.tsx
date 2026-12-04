import {type Gallery, galleryKey} from '@/entities/software';
import {useTranslation} from 'react-i18next';
import {ButtonSkeleton} from '@/shared/ui/button';
import {FileUploadSkeleton} from '@/shared/ui/file-upload';
import {Grid} from '@/shared/ui/grid';
import {Inline} from '@/shared/ui/inline';
import {Skeleton, TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import styles from './ScreenshotsEditor.module.css';

/** About as many as software has (docs/data-loading.md). */
const PICTURES = [1, 2, 3] as const;

export interface ScreenshotsEditorSkeletonProps {
    readonly gallery?: Gallery;
}

/** The pictures of a gallery to change while they load; the galleries other than the screenshots are usually empty, a line says so. */
export function ScreenshotListSkeleton({gallery = 'screenshots'}: ScreenshotsEditorSkeletonProps) {
    const {t} = useTranslation();
    if (gallery !== 'screenshots') {
        return <TextSkeleton/>;
    }
    return (
        <Grid as="ul" desktopColumns={4} tabletColumns={3} mobileColumns={2} gap="md" ariaLabel={t(galleryKey(gallery, 'heading'))}>
            {PICTURES.map((picture) => (
                <li key={picture}>
                    <Stack gap="xs">
                        <Skeleton className={styles.picture}/>
                        <Inline gap="xs" justify="between"><ButtonSkeleton/><ButtonSkeleton size="sm"/></Inline>
                    </Stack>
                </li>
            ))}
        </Grid>
    );
}

/** The whole ScreenshotsEditor before the page knows what it edits: its heading, pictures and the button adding more. */
export function ScreenshotsEditorSkeleton({gallery = 'screenshots'}: ScreenshotsEditorSkeletonProps) {
    return (
        <Stack gap="md">
            <TextSkeleton variant="title"/>
            <ScreenshotListSkeleton gallery={gallery}/>
            <Stack gap="xs">
                <FileUploadSkeleton/>
                <TextSkeleton variant="bodySm" width="lg"/>
            </Stack>
        </Stack>
    );
}
