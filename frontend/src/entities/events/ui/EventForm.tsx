import type {ReactNode} from 'react';
import {useTranslation} from 'react-i18next';
import {eventFormatValues, eventKindValues} from '@/shared/api';
import {Button} from '@/shared/ui/button';
import {ConfirmDialog} from '@/shared/ui/confirm-dialog';
import {Form, FormActions, FormField, FormMessage, FormSection} from '@/shared/ui/form';
import {Input} from '@/shared/ui/input';
import {Select} from '@/shared/ui/select';
import {Textarea} from '@/shared/ui/textarea';
import {TITLE_PROBLEM_KEYS} from '../config/messages';
import {useEventForm} from '../model/event-form-context';

export interface EventFormProps {
    readonly submitLabel: string;
    /** The editor of the event's venues, wired to the form through useEventForm. */
    readonly locations?: ReactNode;
    /** More buttons before the submit button, such as Cancel. */
    readonly actions?: ReactNode;
}

/** The fields of an event inside an EventFormProvider, which holds their values and checks them. */
export function EventForm({submitLabel, locations, actions}: EventFormProps) {
    const {t} = useTranslation();
    const {values, errors, refusals, change, submit, venuesToRemove, confirmVenues, keepVenues, busy, error} = useEventForm();
    const startKnown = values.startDate !== '';

    return (
        <Form onSubmit={submit}>
            {error !== undefined && <FormMessage>{error}</FormMessage>}
            <FormSection title={t('formSections.main')}>
                <FormField label={t('fields.title')} required error={errors.title === undefined ? refusals.title : t(TITLE_PROBLEM_KEYS[errors.title])}>
                    {(control) => <Input {...control} value={values.title} onChange={change('title')} disabled={busy}/>}
                </FormField>
                <FormField label={t('events.kind')} error={refusals.kind}>
                    {(control) => (
                        <Select
                            id={control.id}
                            invalid={control.invalid}
                            describedBy={control.describedBy}
                            value={values.kind}
                            onChange={(raw) => {
                                change('kind')(eventKindValues.find((known) => known === raw) ?? values.kind);
                            }}
                            options={eventKindValues.map((kind) => ({value: kind, label: t(`events.kinds.${kind}`)}))}
                            disabled={busy}
                        />
                    )}
                </FormField>
                <FormField label={t('events.format')} error={refusals.format}>
                    {(control) => (
                        <Select
                            id={control.id}
                            invalid={control.invalid}
                            describedBy={control.describedBy}
                            value={values.format}
                            onChange={(raw) => {
                                change('format')(eventFormatValues.find((known) => known === raw) ?? '');
                            }}
                            placeholder={t('events.notSpecified')}
                            options={eventFormatValues.map((format) => ({value: format, label: t(`events.formats.${format}`)}))}
                            disabled={busy}
                        />
                    )}
                </FormField>
            </FormSection>
            <FormSection title={t('events.dates')}>
                <FormField label={t('events.startDate')} error={refusals.startDate}>
                    {(control) => <Input {...control} type="date" value={values.startDate} onChange={change('startDate')} disabled={busy}/>}
                </FormField>
                <FormField label={t('events.endDate')} error={errors.endDate === undefined ? refusals.endDate : t('events.validation.endBeforeStart')}>
                    {(control) => <Input {...control} type="date" value={values.endDate} onChange={change('endDate')} disabled={busy}/>}
                </FormField>
                <FormField
                    label={t('events.year')}
                    hint={t('events.yearHint')}
                    error={errors.year === undefined ? refusals.year : t('events.validation.yearInvalid')}
                >
                    {(control) => (
                        <Input
                            {...control}
                            type="number"
                            value={startKnown ? values.startDate.slice(0, 4) : values.year}
                            onChange={change('year')}
                            disabled={busy || startKnown}
                        />
                    )}
                </FormField>
            </FormSection>
            <FormSection title={t('events.about')}>
                <FormField label={t('events.website')} error={errors.website === undefined ? refusals.website : t('events.validation.websiteInvalid')}>
                    {(control) => <Input {...control} value={values.website} onChange={change('website')} disabled={busy}/>}
                </FormField>
                <FormField label={t('fields.description')} error={refusals.description}>
                    {(control) => <Textarea {...control} value={values.description} onChange={change('description')} disabled={busy}/>}
                </FormField>
            </FormSection>
            {locations !== undefined && <FormSection title={t('events.venues')}>{locations}</FormSection>}
            <FormActions>
                {actions}
                <Button type="submit" loading={busy}>{submitLabel}</Button>
            </FormActions>
            <ConfirmDialog
                open={venuesToRemove !== null}
                title={t('events.removeVenues')}
                confirmLabel={t('events.removeAndSave')}
                onConfirm={confirmVenues}
                onCancel={keepVenues}
            >
                {t('events.removeVenuesQuestion', {count: venuesToRemove ?? 0})}
            </ConfirmDialog>
        </Form>
    );
}
