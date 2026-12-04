import {FileUploadSkeleton} from '@/shared/ui/file-upload';
import {FormFieldSkeleton, FormFieldsetSkeleton, FormMembersSkeleton, FormPickerSkeleton, FormRow, FormSectionSkeleton, FormSkeleton} from '@/shared/ui/form';
import {TextSkeleton} from '@/shared/ui/skeleton';

/** Loading placeholder shaped like ReleaseForm, section by section. */
export function ReleaseFormSkeleton() {
    return (
        <FormSkeleton columns={2}>
            <FormSectionSkeleton>
                <FormFieldSkeleton fullWidth/>
                <FormRow columns={3}>
                    <FormFieldSkeleton/>
                    <FormFieldSkeleton/>
                    <FormFieldSkeleton hint={2}/>
                </FormRow>
                <FormFieldSkeleton control="textarea" fullWidth/>
            </FormSectionSkeleton>
            <FormSectionSkeleton columns={1}>
                <FormPickerSkeleton hint/>
                <FormFieldsetSkeleton>
                    <TextSkeleton/>
                    <FileUploadSkeleton/>
                    <TextSkeleton variant="caption"/>
                </FormFieldsetSkeleton>
            </FormSectionSkeleton>
            <FormSectionSkeleton columns={1}><FormMembersSkeleton/></FormSectionSkeleton>
        </FormSkeleton>
    );
}
