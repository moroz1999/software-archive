import {useTranslation} from 'react-i18next';
import {Button} from '@/shared/ui/button';
import {Dialog} from '@/shared/ui/dialog';
import {EyeIcon} from '@/shared/ui/icon';
import {Preformatted} from '@/shared/ui/preformatted';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {isTextFile} from '../lib/text-file';
import {useViewTextFile} from '../model/view-text-file-context';
import {ViewTextFileProvider} from '../model/ViewTextFileProvider';

export interface ViewTextFileButtonProps {
    readonly softwareId: string;
    readonly releaseId: string;
    /** The file of the release file; nothing is offered for one that is no plain text. */
    readonly file: {readonly id: string; readonly name: string};
}

/** "View" by a text file of a release, opening its text as it is in a window. */
export function ViewTextFileButton({softwareId, releaseId, file}: ViewTextFileButtonProps) {
    if (!isTextFile(file.name)) {
        return null;
    }
    return (
        <ViewTextFileProvider softwareId={softwareId} releaseId={releaseId} fileId={file.id}>
            <ViewTextFile name={file.name}/>
        </ViewTextFileProvider>
    );
}

/** Lines standing in for a text while it loads. */
const TEXT_LINES = 6;

function ViewTextFile({name}: {readonly name: string}) {
    const {t} = useTranslation();
    const {open, show, close, text} = useViewTextFile();
    return (
        <>
            <Button size="xs" color="transparent" onClick={show}>
                <EyeIcon/>{t('release.viewFile')}
            </Button>
            <Dialog open={open} title={name} onClose={close} width="wide" dismissible>
                {text.isSuccess
                    ? <Preformatted>{text.data}</Preformatted>
                    : text.isPending && (
                        <Stack gap="xs">
                            {Array.from({length: TEXT_LINES}, (_, line) => <TextSkeleton key={line} width="lg"/>)}
                        </Stack>
                    )}
            </Dialog>
        </>
    );
}
