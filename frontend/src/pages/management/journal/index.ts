export {preloadManagementJournalPage, shouldPreloadManagementJournalPage} from './model/preload';

/** The page component, loaded on first use: never export it statically, or it lands in the main bundle. */
export const loadManagementJournalPage = () => import('./ui/ManagementJournalPage').then((module) => module.ManagementJournalPage);
