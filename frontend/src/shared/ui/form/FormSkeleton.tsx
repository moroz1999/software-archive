import type {ReactNode} from 'react';
import {classNames} from '@/shared/lib/class-names';
import {ButtonSkeleton} from '../button';
import {ChipSkeleton} from '../chip';
import {Skeleton, TextSkeleton} from '../skeleton';
import {Stack} from '../stack';
import type {FormColumns} from './Form';
import {FormActions} from './FormActions';
import styles from './Form.module.css';
import boneStyles from './FormSkeleton.module.css';

export interface FormSkeletonProps {
    /** Its sections, or its fields when the form has none. */
    readonly children: ReactNode;
    /** The columns of the form it stands for. */
    readonly columns?: FormColumns;
}

/** A form while its values load: laid out as the form, with Cancel and Save under it. */
export function FormSkeleton({children, columns = 1}: FormSkeletonProps) {
    return (
        <div className={classNames(styles.form, columns === 2 && styles.columns2)} aria-hidden="true">
            {children}
            <FormActions><ButtonSkeleton/><ButtonSkeleton/></FormActions>
        </div>
    );
}

export interface FormSectionSkeletonProps {
    readonly children: ReactNode;
    /** The columns of its fields when not those of the form. */
    readonly columns?: FormColumns;
}

/** A section of a form while it loads: the bone of its title over its rule, then its fields. */
export function FormSectionSkeleton({children, columns}: FormSectionSkeletonProps) {
    return (
        <div className={styles.section}>
            <div className={styles.sectionTitle}><TextSkeleton variant="title"/></div>
            <div className={classNames(styles.fields, columns === 1 && styles.fieldsColumns1, columns === 2 && styles.fieldsColumns2)}>
                {children}
            </div>
        </div>
    );
}

/** What the bone of a control stands for: a line or a text. */
export type FormFieldSkeletonControl = 'input' | 'textarea';

export interface FormFieldSkeletonProps {
    readonly control?: FormFieldSkeletonControl;
    /** The lines of the hint under the control, when it has one. */
    readonly hint?: 1 | 2;
    /** A chosen value stands as a chip over the control. */
    readonly chosen?: boolean;
    /** Spans every column of a two-column section. */
    readonly fullWidth?: boolean;
}

/** A field of a form while it loads: the bone of its label over the bone of its control. */
export function FormFieldSkeleton({control = 'input', hint, chosen = false, fullWidth = false}: FormFieldSkeletonProps) {
    const bone = <Skeleton className={control === 'input' ? boneStyles.input : boneStyles.textarea}/>;
    return (
        <div className={classNames(styles.field, fullWidth && styles.fullWidth)}>
            {/* The line of a label is as high as the text around it, unlike that of a legend. */}
            <TextSkeleton width="sm"/>
            <div className={styles.control}>
                {chosen ? <Stack gap="sm"><ChipSkeleton/>{bone}</Stack> : bone}
                {hint !== undefined && (
                    <div>
                        <TextSkeleton variant="caption" width="lg"/>
                        {hint === 2 && <TextSkeleton variant="caption" width="sm"/>}
                    </div>
                )}
            </div>
        </div>
    );
}

export interface FormFieldsetSkeletonProps {
    /** The bones of its controls; a line of checkboxes by default. */
    readonly children?: ReactNode;
    /** Spans every column of a two-column section. */
    readonly fullWidth?: boolean;
}

/** Controls under one legend while they load: the bone of the legend right over theirs. */
export function FormFieldsetSkeleton({children = <TextSkeleton width="lg"/>, fullWidth = false}: FormFieldsetSkeletonProps) {
    return (
        <div className={classNames(fullWidth && styles.fullWidth)}>
            <TextSkeleton variant="label" width="sm"/>
            <div className={styles.control}>{children}</div>
        </div>
    );
}

export interface FormRowsSkeletonProps {
    /** The rows already there, over the button adding one more. */
    readonly rows: number;
}

/** A list of rows edited in a form while it loads, such as labels or locations. */
export function FormRowsSkeleton({rows}: FormRowsSkeletonProps) {
    return (
        <FormFieldsetSkeleton>
            {Array.from({length: rows}, (_, row) => <Skeleton key={row} className={boneStyles.input}/>)}
            <ButtonSkeleton size="sm"/>
        </FormFieldsetSkeleton>
    );
}

export interface FormPickerSkeletonProps {
    /** The options are a tree, not a list by group. */
    readonly tree?: boolean;
    /** A hint stands under it. */
    readonly hint?: boolean;
}

/** A choice from many options while it loads: its name, the chosen ones, the filter and the box of options. */
export function FormPickerSkeleton({tree = false, hint = false}: FormPickerSkeletonProps) {
    return (
        <Stack gap="sm">
            <Skeleton className={tree ? boneStyles.treePicker : boneStyles.picker}/>
            {hint && <TextSkeleton variant="caption" width="lg"/>}
        </Stack>
    );
}

/** People and groups with their roles while they load: the card of one over the search adding another. */
export function FormMembersSkeleton() {
    return (
        <Stack gap="md">
            <Skeleton className={boneStyles.member}/>
            <FormFieldSkeleton/>
        </Stack>
    );
}
