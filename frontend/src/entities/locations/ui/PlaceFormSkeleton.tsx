import {FormFieldSkeleton, FormSkeleton} from '@/shared/ui/form';
import {PLACE_NAME_LANGUAGES} from '../model/place-form';
import type {PlaceKind} from '../model/geography';

export interface PlaceFormSkeletonProps {
    readonly kind: PlaceKind;
}

/** Loading placeholder shaped like PlaceForm: the names, the country of a city, and the coordinates. */
export function PlaceFormSkeleton({kind}: PlaceFormSkeletonProps) {
    return (
        <FormSkeleton>
            {PLACE_NAME_LANGUAGES.map((language) => <FormFieldSkeleton key={language}/>)}
            {kind === 'city' && <FormFieldSkeleton/>}
            <FormFieldSkeleton/>
            <FormFieldSkeleton/>
        </FormSkeleton>
    );
}
