export {preloadEventViewPage} from './model/preload';

/** The page component, loaded on first use: never export it statically, or it lands in the main bundle. */
export const loadEventViewPage = () => import('./ui/EventViewPage').then((module) => module.EventViewPage);
