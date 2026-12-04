import {classNames} from '@/shared/lib/class-names';
import {Skeleton} from '../skeleton';
import type {ButtonSize} from './Button';
import styles from './ButtonSkeleton.module.css';

export interface ButtonSkeletonProps {
    readonly size?: ButtonSize;
}

const sizeClass: Readonly<Record<ButtonSize, string>> = {xs: styles.xs, sm: styles.sm, md: styles.md};

/** A button with a short label while what it acts on loads: as high as the button of its size. */
export function ButtonSkeleton({size = 'md'}: ButtonSkeletonProps) {
    return <Skeleton className={classNames(styles.bone, sizeClass[size])}/>;
}
