import {classNames} from '@/shared/lib/class-names';
import {Text, type TypographyVariant} from '../typography';
import {Skeleton} from './Skeleton';
import styles from './TextSkeleton.module.css';

export type TextSkeletonWidth = 'xs' | 'sm' | 'md' | 'lg' | 'full';

export interface TextSkeletonProps {
    /** The variant of the text it stands for; `inherit` sits in text already styled, such as a cell of a table. */
    readonly variant?: TypographyVariant | 'inherit';
    /** About as long as the text: a number, a word, a name, a phrase, the whole line. */
    readonly width?: TextSkeletonWidth;
}

const widthClass: Readonly<Record<TextSkeletonWidth, string>> = {
    xs: styles.xs, sm: styles.sm, md: styles.md, lg: styles.lg, full: styles.full,
};

/** A line of text while it loads: a bone in a line of the same variant, so the line is exactly as high as its text. */
export function TextSkeleton({variant = 'body', width = 'md'}: TextSkeletonProps) {
    const large = variant === 'display' || variant === 'headline' || variant === 'title';
    const bone = <Skeleton inline className={classNames(large ? styles.large : styles.small, widthClass[width])}/>;
    return variant === 'inherit' ? bone : <Text as="div" variant={variant}>{bone}</Text>;
}
