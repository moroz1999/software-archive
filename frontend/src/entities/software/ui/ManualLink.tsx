import {Text, TextLink} from '@/shared/ui/typography';
import {type Manual, opensInBrowser} from '../model/manual';
import {fileSizeText} from '../model/release-archive';

/** A manual under its original name, opened in a new tab or downloaded, and what kind of file it is. */
export function ManualLink({manual}: {readonly manual: Manual}) {
    return (
        <>
            <Text><TextLink href={manual.url} target={opensInBrowser(manual) ? '_blank' : '_self'}>{manual.fileName}</TextLink></Text>
            <Text variant="bodySm" tone="muted">{`${manual.format.toUpperCase()}, ${fileSizeText(manual.size)}`}</Text>
        </>
    );
}
