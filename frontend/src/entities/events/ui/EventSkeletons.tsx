import {FormFieldSkeleton, FormRowsSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {Stack} from '@/shared/ui/stack';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like the header of an event: its kind, dates and place. */
export function EventHeaderSkeleton() {
    return (
        <Stack gap="lg">
            {['kind', 'dates', 'place'].map((section) => (
                <Stack key={section} gap="xs">
                    <TextSkeleton variant="label" width="sm"/>
                    <TextSkeleton/>
                </Stack>
            ))}
        </Stack>
    );
}

/** Loading placeholder shaped like EventForm: what it is, its dates, about it and its venues. */
export function EventFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
            </FormSectionSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
                <FormFieldSkeleton hint={1}/>
            </FormSectionSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton control="textarea"/>
            </FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={0}/></FormSectionSkeleton>
        </FormSkeleton>
    );
}

/** Loading placeholder shaped like CompoForm. */
export function CompoFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
            </FormSectionSkeleton>
        </FormSkeleton>
    );
}
