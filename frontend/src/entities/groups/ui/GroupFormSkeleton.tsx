import {FormFieldSkeleton, FormFieldsetSkeleton, FormMembersSkeleton, FormRowsSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like GroupForm: its name, types and notes, its labels, locations, members and sources. */
export function GroupFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldsetSkeleton/>
                <FormFieldSkeleton control="textarea"/>
            </FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={1}/></FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={0}/></FormSectionSkeleton>
            <FormSectionSkeleton><FormMembersSkeleton/></FormSectionSkeleton>
            <FormSectionSkeleton><TextSkeleton/></FormSectionSkeleton>
        </FormSkeleton>
    );
}
