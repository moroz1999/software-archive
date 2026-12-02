import {useTranslation} from 'react-i18next';
import {Spinner} from '@/shared/ui/spinner';
import {Text} from '@/shared/ui/typography';
import {usePlayRelease} from '../model/play-release-context';
import styles from './Emulator.module.css';

/** The screen of the emulator; why it stays dark in its place. */
export function Emulator({title}: {readonly title: string}) {
    const {t} = useTranslation();
    const {loaded, run, frame, starting, problem} = usePlayRelease();
    if (problem !== undefined) {
        return <Text role="alert" tone="danger">{t(`release.launchErrors.${problem}`)}</Text>;
    }
    return (
        <div className={styles.screen}>
            {loaded && (
                <iframe key={run} ref={frame} title={t('release.emulatorNamed', {title})} allow="autoplay; fullscreen; gamepad" className={styles.frame}/>
            )}
            {starting && <Spinner label={t('release.emulatorLoading')} className={styles.wait}/>}
        </div>
    );
}
