import {useTranslation} from 'react-i18next';
import {findWorks} from '@/entities/events';
import {FormField, FormMessage} from '@/shared/ui/form';
import {Input} from '@/shared/ui/input';
import {MultiEntityAutocomplete} from '@/shared/ui/multi-entity-autocomplete';
import {Stack} from '@/shared/ui/stack';
import {Textarea} from '@/shared/ui/textarea';
import type {WorkOption} from '../model/entry-form';
import {useEntryForm} from '../model/entry-form-context';

/** Works of every platform whose title has the words typed, each named with its platform. */
async function findWorkOptions(query: string, signal: AbortSignal): Promise<readonly WorkOption[]> {
    const works = await findWorks(query, signal);
    return works.map((work) => ({...work, type: 'software', title: `${work.title} — ${work.platform}`}));
}

/** The fields of an entry dialog: the work, when one is to be chosen, its place and its notes. */
export function EntryFields({withWork}: {readonly withWork: boolean}) {
    const {t} = useTranslation();
    const {values, errors, refusals, chooseWork, change, busy, error} = useEntryForm();
    return (
        <Stack gap="md">
            {error !== undefined && <FormMessage>{error}</FormMessage>}
            {withWork && (
                <FormField label={t('events.work')} required error={errors.work === undefined ? refusals.work : t('events.validation.workRequired')}>
                    {(control) => (
                        <MultiEntityAutocomplete
                            id={control.id}
                            invalid={control.invalid}
                            describedBy={control.describedBy}
                            value={values.work === null ? [] : [values.work]}
                            onChange={(chosen) => {
                                chooseWork(chosen.at(-1) ?? null);
                            }}
                            load={findWorkOptions}
                            queryKey="entry-works"
                            disabled={busy}
                        />
                    )}
                </FormField>
            )}
            <FormField label={t('events.placeLabel')} error={errors.place === undefined ? refusals.place : t('events.validation.placeInvalid')}>
                {(control) => <Input {...control} type="number" value={values.place} onChange={change('place')} disabled={busy}/>}
            </FormField>
            <FormField label={t('events.notes')} error={refusals.notes}>
                {(control) => <Textarea {...control} value={values.notes} onChange={change('notes')} disabled={busy}/>}
            </FormField>
        </Stack>
    );
}
