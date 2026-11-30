import {useTranslation} from 'react-i18next';
import {Inline} from '@/shared/ui/inline';
import {Text} from '@/shared/ui/typography';
import styles from './PlaceMark.module.css';

type Medal = 'gold' | 'silver' | 'bronze';

const MEDALS: readonly Medal[] = ['gold', 'silver', 'bronze'];
const MEDAL_CLASS: Readonly<Record<Medal, string>> = {gold: styles.gold, silver: styles.silver, bronze: styles.bronze};

export interface PlaceMarkProps {
    /** The place recorded, null for an entry without one. */
    readonly place: number | null;
}

/** A place of the results as a number, the first three marked; a dash for an entry without a place. */
export function PlaceMark({place}: PlaceMarkProps) {
    const {t} = useTranslation();
    if (place === null) {
        return <Text as="span" tone="muted">—</Text>;
    }
    const medal = MEDALS[place - 1];
    return (
        <Inline as="span" gap="xs" align="center">
            {medal !== undefined && <span role="img" aria-label={t(`events.medals.${medal}`)} data-medal={medal} className={MEDAL_CLASS[medal]}/>}
            <Text as="span">{String(place)}</Text>
        </Inline>
    );
}
