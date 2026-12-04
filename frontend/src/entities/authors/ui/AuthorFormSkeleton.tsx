import {FormFieldSkeleton, FormRowsSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like AuthorForm: the real name and the notes, the labels, the locations and the sources. */
export function AuthorFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton control="textarea"/>
            </FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={1}/></FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={0}/></FormSectionSkeleton>
            <FormSectionSkeleton><TextSkeleton/></FormSectionSkeleton>
        </FormSkeleton>
    );
}
