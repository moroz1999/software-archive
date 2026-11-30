export {preloadCompoEditPage, shouldPreloadCompoEditPage} from './model/preload';

/** The page component, loaded on first use: never export it statically, or it lands in the main bundle. */
export const loadCompoEditPage = () => import('./ui/CompoEditPage').then((module) => module.CompoEditPage);
