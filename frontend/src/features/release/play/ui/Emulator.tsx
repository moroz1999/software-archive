import {useEffect, useRef} from 'react';
import {useTranslation} from 'react-i18next';
import {classNames} from '@/shared/lib/class-names';
import {Spinner} from '@/shared/ui/spinner';
import {Text} from '@/shared/ui/typography';
import {usePlayRelease} from '../model/play-release-context';
import styles from './Emulator.module.css';

/** The screen of the emulator; why it stays dark in its place. */
export function Emulator({title}: {readonly title: string}) {
    const {t} = useTranslation();
    const {emulator: {picture}, loaded, run, frame, starting, problem} = usePlayRelease();
    const screen = useRef<HTMLDivElement>(null);

    // A point of the picture is a whole number of points of the screen, which the page may be zoomed against.
    useEffect(() => {
        if (picture === undefined) {
            return undefined;
        }
        const measure = () => {
            screen.current?.style.setProperty('--emulator-picture-width', `${String(picture.width / window.devicePixelRatio)}px`);
            screen.current?.style.setProperty('--emulator-picture-ratio', String(picture.width / picture.height));
        };
        measure();
        window.addEventListener('resize', measure);
        return () => {
            window.removeEventListener('resize', measure);
        };
    }, [picture]);

    if (problem !== undefined) {
        return <Text role="alert" tone="danger">{t(`release.launchErrors.${problem}`)}</Text>;
    }
    return (
        <div ref={screen} className={classNames(styles.screen, picture !== undefined && styles.multiple)}>
            {loaded && (
                <iframe key={run} ref={frame} title={t('release.emulatorNamed', {title})} allow="autoplay; fullscreen; gamepad" className={styles.frame}/>
            )}
            {starting && <Spinner label={t('release.emulatorLoading')} className={styles.wait}/>}
        </div>
    );
}
