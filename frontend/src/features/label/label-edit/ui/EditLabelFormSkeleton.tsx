import {FormFieldSkeleton, FormFieldsetSkeleton, FormRowsSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like EditLabelForm: the name and whose it is, the locations and the sources. */
export function EditLabelFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldsetSkeleton><FormFieldSkeleton chosen/></FormFieldsetSkeleton>
            </FormSectionSkeleton>
            <FormSectionSkeleton><FormRowsSkeleton rows={0}/></FormSectionSkeleton>
            <FormSectionSkeleton><TextSkeleton/></FormSectionSkeleton>
        </FormSkeleton>
    );
}
