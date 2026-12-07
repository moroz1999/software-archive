import {useState} from 'react';
import {classNames} from '@/shared/lib/class-names';
import type {Picture} from '../screenshot-gallery';
import styles from './CardScreenshots.module.css';

export interface CardScreenshotsProps {
    /** The pictures, in their order; at least one. */
    readonly pictures: readonly Picture[];
    /** What the pictures show, for assistive technology. */
    readonly alt: string;
}

/**
 * The screenshots of a card in a 4:3 frame: the first is shown, and pointing across the frame goes through the others,
 * each owning an equal strip of its width; leaving the frame shows the first again.
 */
export function CardScreenshots({pictures: shownPictures, alt}: CardScreenshotsProps) {
    const urls = shownPictures.map((picture) => picture.url);
    const screens = shownPictures.map((picture) => picture.aspectRatio !== undefined);
    // The pointer is over a picture of these pictures; other pictures start from the first again.
    const pictures = urls.join('\n');
    const [pointed, setPointed] = useState<{readonly pictures: string; readonly index: number} | null>(null);
    const shown = pointed?.pictures === pictures ? pointed.index : 0;
    // A picture is put in the frame, and so loaded, only once shown: hidden ones in the frame would load at once.
    const [seen, setSeen] = useState<{readonly pictures: string; readonly indexes: readonly number[]}>({pictures, indexes: []});
    const shownBefore = seen.pictures === pictures ? seen.indexes : [];

    return (
        <div className={styles.frame} onPointerLeave={() => {
            setPointed(null);
        }}>
            {urls.map((url, index) => (index === 0 || index === shown || shownBefore.includes(index)) && (
                <img
                    key={url}
                    src={url}
                    // Only the shown picture speaks: the others are the same thing a pointer away.
                    alt={index === shown ? alt : ''}
                    loading="lazy"
                    className={classNames(styles.picture, index === shown && styles.shown, screens[index] === true && styles.screen)}
                />
            ))}
            {urls.length > 1 && (
                <div className={styles.strips}>
                    {urls.map((url, index) => (
                        <div
                            key={url}
                            className={classNames(styles.strip, index === shown && styles.active)}
                            onPointerEnter={() => {
                                setPointed({pictures, index});
                                setSeen((before) => ({
                                    pictures,
                                    indexes: before.pictures === pictures ? [...before.indexes, index] : [index],
                                }));
                            }}
                        />
                    ))}
                </div>
            )}
        </div>
    );
}
