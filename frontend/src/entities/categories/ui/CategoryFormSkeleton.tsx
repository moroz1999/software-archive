import {FormFieldSkeleton, FormSkeleton} from '@/shared/ui/form';
import {CATEGORY_TITLE_LANGUAGES} from '../model/category-form';

/** Loading placeholder shaped like CategoryForm: the title in every language and the parent. */
export function CategoryFormSkeleton() {
    return (
        <FormSkeleton>
            {CATEGORY_TITLE_LANGUAGES.map((language) => <FormFieldSkeleton key={language}/>)}
            <FormFieldSkeleton/>
        </FormSkeleton>
    );
}
