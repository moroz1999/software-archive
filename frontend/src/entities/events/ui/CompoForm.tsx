import type {ReactNode} from 'react';
import {useTranslation} from 'react-i18next';
import {compoTypeValues} from '@/shared/api';
import {Button} from '@/shared/ui/button';
import {Form, FormActions, FormField, FormMessage, FormSection} from '@/shared/ui/form';
import {Input} from '@/shared/ui/input';
import {Select} from '@/shared/ui/select';
import {TITLE_PROBLEM_KEYS} from '../config/messages';
import {useCompoForm} from '../model/compo-form-context';

export interface CompoFormProps {
    readonly submitLabel: string;
    /** More buttons before the submit button, such as Cancel. */
    readonly actions?: ReactNode;
}

/** The fields of a compo inside a CompoFormProvider: its official title, its type and the source of its results. */
export function CompoForm({submitLabel, actions}: CompoFormProps) {
    const {t} = useTranslation();
    const {values, errors, refusals, change, submit, busy, error} = useCompoForm();
    return (
        <Form onSubmit={submit}>
            {error !== undefined && <FormMessage>{error}</FormMessage>}
            <FormSection title={t('formSections.main')}>
                <FormField label={t('fields.title')} required error={errors.title === undefined ? refusals.title : t(TITLE_PROBLEM_KEYS[errors.title])}>
                    {(control) => <Input {...control} value={values.title} onChange={change('title')} disabled={busy}/>}
                </FormField>
                <FormField label={t('fields.type')} error={refusals.type}>
                    {(control) => (
                        <Select
                            id={control.id}
                            invalid={control.invalid}
                            describedBy={control.describedBy}
                            value={values.type}
                            onChange={(raw) => {
                                change('type')(compoTypeValues.find((known) => known === raw) ?? '');
                            }}
                            placeholder={t('events.notSpecified')}
                            options={compoTypeValues.map((type) => ({value: type, label: t(`events.compoTypes.${type}`)}))}
                            disabled={busy}
                        />
                    )}
                </FormField>
                <FormField label={t('events.resultsSource')} error={errors.resultsUrl === undefined ? refusals.resultsUrl : t('events.validation.websiteInvalid')}>
                    {(control) => <Input {...control} value={values.resultsUrl} onChange={change('resultsUrl')} disabled={busy}/>}
                </FormField>
            </FormSection>
            <FormActions>
                {actions}
                <Button type="submit" loading={busy}>{submitLabel}</Button>
            </FormActions>
        </Form>
    );
}
