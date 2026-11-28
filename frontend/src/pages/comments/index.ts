export {preloadCommentsPage, shouldPreloadCommentsPage} from './model/preload';

/** The page component, loaded on first use: never export it statically, or it lands in the main bundle. */
export const loadCommentsPage = () => import('./ui/CommentsPage').then((module) => module.CommentsPage);
