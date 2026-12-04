import {FormFieldSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {GRANTED_GROUPS} from '../model/user-form';

/** Loading placeholder shaped like EditUserForm: the name and the email, then the groups with their note. */
export function EditUserFormSkeleton() {
    return (
        <FormSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
            </FormSectionSkeleton>
            <FormSectionSkeleton>
                {GRANTED_GROUPS.map((group) => <TextSkeleton key={group}/>)}
                <TextSkeleton variant="caption" width="lg"/>
            </FormSectionSkeleton>
        </FormSkeleton>
    );
}
