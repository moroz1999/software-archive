import {FormFieldSkeleton, FormFieldsetSkeleton, FormSkeleton} from '@/shared/ui/form';
import {HARDWARE_NAME_LANGUAGES} from '../model/hardware-form';
import type {HardwareKind} from '../model/hardware';

export interface HardwareFormSkeletonProps {
    readonly kind: HardwareKind;
}

/** Loading placeholder shaped like HardwareForm: the code, the names, and for hardware its group and platforms. */
export function HardwareFormSkeleton({kind}: HardwareFormSkeletonProps) {
    return (
        <FormSkeleton>
            <FormFieldSkeleton/>
            {HARDWARE_NAME_LANGUAGES.map((language) => <FormFieldSkeleton key={language}/>)}
            {kind === 'hardware' && (
                <>
                    <FormFieldSkeleton/>
                    <FormFieldsetSkeleton/>
                </>
            )}
        </FormSkeleton>
    );
}
