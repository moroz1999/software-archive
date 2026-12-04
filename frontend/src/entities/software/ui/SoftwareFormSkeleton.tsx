import {lineageReworkValues} from '@/shared/api';
import {FormFieldSkeleton, FormFieldsetSkeleton, FormMembersSkeleton, FormPickerSkeleton, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {Inline} from '@/shared/ui/inline';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like SoftwareForm, section by section. */
export function SoftwareFormSkeleton() {
    return (
        <FormSkeleton columns={2}>
            <FormSectionSkeleton>
                <FormFieldSkeleton fullWidth/>
                <FormFieldSkeleton/>
                <FormFieldSkeleton hint={1}/>
                <FormFieldSkeleton/>
                <FormFieldSkeleton control="textarea" fullWidth/>
                <FormFieldSkeleton control="textarea" fullWidth/>
            </FormSectionSkeleton>
            <FormSectionSkeleton columns={1}>
                <FormPickerSkeleton/>
                <FormPickerSkeleton tree/>
                <FormFieldSkeleton/>
            </FormSectionSkeleton>
            <FormSectionSkeleton>
                <FormFieldSkeleton/>
                <FormFieldSkeleton/>
                <FormFieldsetSkeleton fullWidth>
                    <Inline gap="md" wrap>{lineageReworkValues.map((kind) => <TextSkeleton key={kind} width="lg"/>)}</Inline>
                </FormFieldsetSkeleton>
                <FormFieldSkeleton fullWidth/>
            </FormSectionSkeleton>
            <FormSectionSkeleton columns={1}><FormMembersSkeleton/></FormSectionSkeleton>
            <FormSectionSkeleton columns={1}><TextSkeleton/></FormSectionSkeleton>
        </FormSkeleton>
    );
}
