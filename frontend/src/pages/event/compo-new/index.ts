export {preloadCompoNewPage} from './model/preload';

/** The page component, loaded on first use: never export it statically, or it lands in the main bundle. */
export const loadCompoNewPage = () => import('./ui/CompoNewPage').then((module) => module.CompoNewPage);
