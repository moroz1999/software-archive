import {TextLink} from '../typography';
import styles from './LinkedText.module.css';

/** A web address in plain text; what ends a sentence after it is not part of it. */
const WEB_ADDRESS = /https?:\/\/[^\s<>"']+[^\s<>"'.,;:!?)\]}]/gu;

export interface LinkedTextProps {
    /** Plain text: its line breaks are kept, its web addresses become links, anything else is shown as written. */
    readonly text: string;
}

/** Plain text written by a person, such as a comment, with its web addresses as links. */
export function LinkedText({text}: LinkedTextProps) {
    const parts: (string | {readonly url: string; readonly at: number})[] = [];
    let last = 0;
    for (const match of text.matchAll(WEB_ADDRESS)) {
        parts.push(text.slice(last, match.index), {url: match[0], at: match.index});
        last = match.index + match[0].length;
    }
    parts.push(text.slice(last));
    return (
        <span className={styles.text}>
            {parts.map((part) => (typeof part === 'string' ? part : <TextLink key={part.at} href={part.url}>{part.url}</TextLink>))}
        </span>
    );
}
