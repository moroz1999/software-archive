import type {KeyboardEventHandler, Ref} from 'react';
import {classNames} from '@/shared/lib/class-names';
import styles from './Input.module.css';

export interface InputProps {
    readonly id: string;
    readonly value: string;
    /** The new text, not the event. */
    readonly onChange: (value: string) => void;
    readonly type?: 'text' | 'date' | 'number' | 'search' | 'email' | 'password';
    /** What the browser may fill in: `username`, `email`, `current-password`, `new-password`. */
    readonly autoComplete?: string;
    /** A hint shown while the input is empty. */
    readonly placeholder?: string;
    /** Accessible name when no label points to the input. */
    readonly ariaLabel?: string | undefined;
    readonly invalid?: boolean | undefined;
    /** Id of the element describing the input, such as its error. */
    readonly describedBy?: string | undefined;
    readonly disabled?: boolean;
    /** A value has to be given; said to assistive technology, the form checks it itself. */
    readonly required?: boolean;
    readonly maxLength?: number;
    /** External contour only; see docs/styles.md. */
    readonly className?: string;
    readonly role?: 'combobox';
    readonly ariaAutocomplete?: 'list';
    readonly ariaControls?: string | undefined;
    readonly ariaExpanded?: boolean | undefined;
    readonly ariaActiveDescendant?: string | undefined;
    readonly onKeyDown?: KeyboardEventHandler<HTMLInputElement>;
    readonly onFocus?: () => void;
    readonly onBlur?: () => void;
    readonly inputRef?: Ref<HTMLInputElement>;
}

/** One-line input of a text, an email, a password or a date. */
export function Input({id, value, onChange, type = 'text', autoComplete, ariaLabel, invalid = false, describedBy, disabled, required = false, maxLength, placeholder, className, role, ariaAutocomplete, ariaControls, ariaExpanded, ariaActiveDescendant, onKeyDown, onFocus, onBlur, inputRef}: InputProps) {
    return (
        <input
            id={id}
            type={type}
            autoComplete={autoComplete}
            value={value}
            onChange={(event) => {
                onChange(event.target.value);
            }}
            aria-label={ariaLabel}
            aria-invalid={invalid}
            aria-required={required || undefined}
            aria-describedby={describedBy}
            role={role}
            aria-autocomplete={ariaAutocomplete}
            aria-controls={ariaControls}
            aria-expanded={ariaExpanded}
            aria-activedescendant={ariaActiveDescendant}
            disabled={disabled}
            maxLength={maxLength}
            placeholder={placeholder}
            className={classNames(styles.input, invalid && styles.invalid, className)}
            onKeyDown={onKeyDown}
            onFocus={onFocus}
            onBlur={onBlur}
            ref={inputRef}
        />
    );
}
