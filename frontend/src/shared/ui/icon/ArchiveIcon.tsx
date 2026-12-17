import {classNames} from '@/shared/lib/class-names';
import type {IconProps} from './SearchIcon';
import styles from './Icon.module.css';

/** A sheet with a zipper, a file that holds others, in the color of the text around it; decorative, the control or the text beside it names it. */
export function ArchiveIcon({className}: IconProps) {
    return (
        <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false" className={classNames(styles.icon, className)}>
            <g fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round">
                <path d="M14 3H6.5A1.5 1.5 0 0 0 5 4.5v15A1.5 1.5 0 0 0 6.5 21h11a1.5 1.5 0 0 0 1.5-1.5V8z"/>
                <path d="M14 3v5h5"/>
                <path d="M10 5h1M10 8h1M10 11h1M9.5 14h2v3h-2z"/>
            </g>
        </svg>
    );
}
