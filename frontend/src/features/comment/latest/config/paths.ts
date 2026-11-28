import {pageParam} from '@/shared/lib/page-param';

/** The page of the latest comments of the archive. */
export const COMMENTS_PATH = '/comments';

/** The address of a page of the latest comments, counted from 0; the first one has none. */
export function commentsHref(page: number): string {
    const param = pageParam(page);
    return param === null ? COMMENTS_PATH : `${COMMENTS_PATH}?page=${param}`;
}
