import {type TitleProblem, titleProblem} from '@/shared/lib/form-rules';
import type {CompoDetails, CompoType} from './event';

/** What the compo form holds while it is being filled; an empty text is not known. */
export interface CompoFormValues {
    readonly title: string;
    /** Empty while the type is not specified. */
    readonly type: CompoType | '';
    readonly resultsUrl: string;
}

/** A compo to be created or saved, as the form produced it. */
export interface CompoDraft {
    readonly title: string;
    readonly type: CompoType | null;
    readonly resultsUrl: string | null;
}

export interface CompoFormErrors {
    readonly title?: TitleProblem;
    readonly resultsUrl?: 'invalid';
}

export type CompoFormResult =
    | {readonly ok: true; readonly draft: CompoDraft}
    | {readonly ok: false; readonly errors: CompoFormErrors};

const WEB_ADDRESS = /^https?:\/\/[^\s/?#]+/iu;

/** Checks the format rules of the form (docs/domain/events.md): the official title, a source of http or https. */
export function validateCompoForm(values: CompoFormValues): CompoFormResult {
    const title = titleProblem(values.title) ?? undefined;
    const url = values.resultsUrl.trim();
    const resultsUrl = url !== '' && !WEB_ADDRESS.test(url) ? 'invalid' : undefined;
    if (title !== undefined || resultsUrl !== undefined) {
        return {ok: false, errors: {...(title === undefined ? {} : {title}), ...(resultsUrl === undefined ? {} : {resultsUrl})}};
    }
    return {ok: true, draft: {title: values.title, type: values.type === '' ? null : values.type, resultsUrl: url === '' ? null : url}};
}

/** The form values of an existing compo, or of an empty form. */
export function toCompoFormValues(compo?: CompoDetails): CompoFormValues {
    return {title: compo?.title ?? '', type: compo?.type ?? '', resultsUrl: compo?.resultsUrl ?? ''};
}
