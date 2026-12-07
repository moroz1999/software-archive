import {useCallback, useState} from 'react';
import {useTranslation} from 'react-i18next';
import type {ReleaseLaunch, SoftwareRelease} from '@/entities/software';
import {Button} from '@/shared/ui/button';
import {Dialog} from '@/shared/ui/dialog';
import {Inline} from '@/shared/ui/inline';
import {Stack} from '@/shared/ui/stack';
import {Text, TextLink} from '@/shared/ui/typography';
import {usePlayRelease} from '../model/play-release-context';
import {PlayReleaseProvider} from '../model/PlayReleaseProvider';
import {Emulator} from './Emulator';
import {LaunchFileChoice} from './LaunchFileChoice';

export interface PlayReleaseButtonProps {
    readonly softwareId: string;
    readonly release: SoftwareRelease;
    /** The gallery a screenshot taken in the emulator is stored in; none for whoever may not change it. */
    readonly screenshotsOf?: 'software' | 'release' | undefined;
}

/** Starts the release in the emulator, in a window; nothing for a release that cannot be started. */
export function PlayReleaseButton({softwareId, release, screenshotsOf}: PlayReleaseButtonProps) {
    const {t} = useTranslation();
    const [open, setOpen] = useState(false);
    // Asked anew every time the window is opened.
    const [chosen, setChosen] = useState<ReleaseLaunch['files'][number]>();
    // The same function on every render: the window takes the focus back from the emulator when it changes.
    const close = useCallback(() => {
        setOpen(false);
        setChosen(undefined);
    }, []);
    const files = release.launch?.files ?? [];
    const only = files.length === 1 ? files[0] : undefined;
    const file = chosen ?? only;
    if (release.launch == null || files.length === 0) {
        return null;
    }
    return (
        <>
            <Button
                ariaLabel={t('release.playNamed', {title: release.title})}
                ariaHasPopup="dialog"
                onClick={() => {
                    setOpen(true);
                }}
            >
                {t('release.play')}
            </Button>
            <Dialog open={open} title={release.title} onClose={close} dismissible width={file === undefined ? 'md' : 'picture'}>
                {file === undefined
                    ? <LaunchFileChoice files={files} onChoose={setChosen}/>
                    : (
                        <PlayReleaseProvider softwareId={softwareId} releaseId={release.id} machine={release.launch.machine} file={file} screenshotsOf={screenshotsOf}>
                            <Stack gap="md" align="center">
                                <Emulator title={release.title}/>
                                <EmulatorControls onChooseAnother={only === undefined ? () => {
                                    setChosen(undefined);
                                } : undefined}
                                />
                            </Stack>
                        </PlayReleaseProvider>
                    )}
            </Dialog>
        </>
    );
}

/** The controls of the running emulator; choosing another file is offered only when there is another. */
function EmulatorControls({onChooseAnother}: {readonly onChooseAnother: (() => void) | undefined}) {
    const {t} = useTranslation();
    const {emulator, loaded, problem, restart, monitor, switchMonitor, goFullScreen} = usePlayRelease();
    const idle = !loaded || problem !== undefined;
    return (
        <Inline gap="md" align="center" justify="center" wrap>
            <Button color="secondary" onClick={restart} disabled={idle}>{t('release.restart')}</Button>
            <Button color="secondary" onClick={goFullScreen} disabled={idle}>{t('release.fullScreen')}</Button>
            {onChooseAnother !== undefined && <Button color="secondary" onClick={onChooseAnother}>{t('release.chooseAnotherFile')}</Button>}
            {emulator.monitors && <Button color="secondary" onClick={switchMonitor} disabled={idle}>{t(monitor === 'colour' ? 'release.monitor.mono' : 'release.monitor.colour')}</Button>}
            <Text variant="bodySm" tone="muted">{t('release.emulator')} <TextLink href={emulator.homepage}>{emulator.name}</TextLink></Text>
        </Inline>
    );
}
