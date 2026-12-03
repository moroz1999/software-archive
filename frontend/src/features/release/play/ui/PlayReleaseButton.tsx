import {useCallback, useState} from 'react';
import {useTranslation} from 'react-i18next';
import type {SoftwareRelease} from '@/entities/software';
import {Button} from '@/shared/ui/button';
import {Dialog} from '@/shared/ui/dialog';
import {Inline} from '@/shared/ui/inline';
import {Stack} from '@/shared/ui/stack';
import {Text, TextLink} from '@/shared/ui/typography';
import {usePlayRelease} from '../model/play-release-context';
import {PlayReleaseProvider} from '../model/PlayReleaseProvider';
import {Emulator} from './Emulator';

export interface PlayReleaseButtonProps {
    readonly softwareId: string;
    readonly release: SoftwareRelease;
}

/** Starts the release in the emulator, in a window; nothing for a release that cannot be started. */
export function PlayReleaseButton({softwareId, release}: PlayReleaseButtonProps) {
    const {t} = useTranslation();
    const [open, setOpen] = useState(false);
    // The same function on every render: the window takes the focus back from the emulator when it changes.
    const close = useCallback(() => {
        setOpen(false);
    }, []);
    const file = release.launch?.files[0];
    if (release.launch == null || file === undefined) {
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
            <Dialog open={open} title={release.title} onClose={close} dismissible width="picture">
                <PlayReleaseProvider softwareId={softwareId} releaseId={release.id} machine={release.launch.machine} file={file}>
                    <Stack gap="md" align="center">
                        <Emulator title={release.title}/>
                        <EmulatorControls/>
                    </Stack>
                </PlayReleaseProvider>
            </Dialog>
        </>
    );
}

function EmulatorControls() {
    const {t} = useTranslation();
    const {emulator, loaded, problem, restart, monitor, switchMonitor, goFullScreen} = usePlayRelease();
    const idle = !loaded || problem !== undefined;
    return (
        <Inline gap="md" align="center" justify="center" wrap>
            <Button color="secondary" onClick={restart} disabled={idle}>{t('release.restart')}</Button>
            <Button color="secondary" onClick={goFullScreen} disabled={idle}>{t('release.fullScreen')}</Button>
            {emulator.monitors && <Button color="secondary" onClick={switchMonitor} disabled={idle}>{t(monitor === 'colour' ? 'release.monitor.mono' : 'release.monitor.colour')}</Button>}
            <Text variant="bodySm" tone="muted">{t('release.emulator')} <TextLink href={emulator.homepage}>{emulator.name}</TextLink></Text>
        </Inline>
    );
}
