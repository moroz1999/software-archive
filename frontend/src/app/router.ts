import type {QueryClient} from '@tanstack/react-query';
import {createBrowserRouter, type RouteObject} from 'react-router';
import {AUTHOR_EDIT_ROUTE, AUTHOR_NEW_PATH, AUTHOR_ROUTE, AUTHORS_PATH} from '@/entities/authors';
import {CATEGORIES_PATH, CATEGORY_EDIT_ROUTE, CATEGORY_NEW_PATH} from '@/entities/categories';
import {HARDWARE_EDIT_ROUTE, HARDWARE_GROUP_EDIT_ROUTE, HARDWARE_GROUP_NEW_PATH, HARDWARE_NEW_PATH, HARDWARE_PATH} from '@/entities/hardware';
import {CITY_EDIT_ROUTE, CITY_NEW_PATH, COUNTRY_EDIT_ROUTE, COUNTRY_NEW_PATH, GEOGRAPHY_PATH} from '@/entities/locations';
import {COMPO_EDIT_ROUTE, COMPO_NEW_ROUTE, EVENT_EDIT_ROUTE, EVENT_NEW_PATH, EVENT_ROUTE, EVENTS_PATH} from '@/entities/events';
import {GROUP_EDIT_ROUTE, GROUP_NEW_PATH, GROUP_ROUTE, GROUPS_PATH} from '@/entities/groups';
import {COMMENTS_PATH} from '@/features/comment/latest';
import {LABEL_EDIT_ROUTE, LABEL_NEW_PATH, LABEL_ROUTE} from '@/entities/labels';
import {MANAGEMENT_USER_EDIT_ROUTE, MANAGEMENT_USERS_PATH, REGISTER_PATH, VERIFY_EMAIL_PATH} from '@/entities/users';
import {RELEASE_EDIT_ROUTE, RELEASE_NEW_ROUTE, RELEASE_ROUTE, SOFTWARE_EDIT_ROUTE, SOFTWARE_LIST_PATH, SOFTWARE_NEW_PATH, SOFTWARE_ROUTE} from '@/entities/software';
import {loadAuthorEditPage, preloadAuthorEditPage} from '@/pages/author-edit';
import {loadAuthorNewPage, preloadAuthorNewPage} from '@/pages/author-new';
import {loadAuthorViewPage, preloadAuthorViewPage} from '@/pages/author-view';
import {loadAuthorsPage, preloadAuthorsPage, shouldPreloadAuthorsPage} from '@/pages/authors';
import {loadCategoriesPage, preloadCategoriesPage} from '@/pages/categories';
import {loadCategoryEditPage, preloadCategoryEditPage} from '@/pages/category-edit';
import {loadCategoryNewPage, preloadCategoryNewPage} from '@/pages/category-new';
import {loadManagementGeographyPage, preloadManagementGeographyPage} from '@/pages/management/geography';
import {loadHardwareEditPage, loadHardwareGroupEditPage, preloadHardwareEditPage, preloadHardwareGroupEditPage} from '@/pages/management/hardware-edit';
import {loadHardwareGroupNewPage, loadHardwareNewPage, preloadHardwareNewPage} from '@/pages/management/hardware-new';
import {loadManagementHardwarePage, preloadManagementHardwarePage} from '@/pages/management/hardware';
import {loadManagementImportsPage, preloadManagementImportsPage} from '@/pages/management/imports';
import {loadManagementJournalPage, preloadManagementJournalPage, shouldPreloadManagementJournalPage} from '@/pages/management/journal';
import {loadCityEditPage, loadCountryEditPage, preloadCityEditPage, preloadCountryEditPage} from '@/pages/management/place-edit';
import {loadCityNewPage, loadCountryNewPage, preloadCityNewPage} from '@/pages/management/place-new';
import {loadManagementUserEditPage, preloadManagementUserEditPage} from '@/pages/management/user-edit';
import {loadManagementUsersPage, preloadManagementUsersPage, shouldPreloadManagementUsersPage} from '@/pages/management/users';
import {loadCompoEditPage, preloadCompoEditPage, shouldPreloadCompoEditPage} from '@/pages/event/compo-edit';
import {loadCompoNewPage, preloadCompoNewPage} from '@/pages/event/compo-new';
import {loadEventEditPage, preloadEventEditPage} from '@/pages/event/event-edit';
import {loadEventNewPage, preloadEventNewPage} from '@/pages/event/event-new';
import {loadEventViewPage, preloadEventViewPage} from '@/pages/event/event-view';
import {loadEventsPage, preloadEventsPage, shouldPreloadEventsPage} from '@/pages/event/events';
import {loadGroupEditPage, preloadGroupEditPage} from '@/pages/group-edit';
import {loadGroupNewPage, preloadGroupNewPage} from '@/pages/group-new';
import {loadGroupViewPage, preloadGroupViewPage} from '@/pages/group-view';
import {loadLabelEditPage, preloadLabelEditPage} from '@/pages/label/label-edit';
import {loadLabelNewPage, preloadLabelNewPage} from '@/pages/label/label-new';
import {loadLabelViewPage, preloadLabelViewPage} from '@/pages/label/label-view';
import {loadCommentsPage, preloadCommentsPage, shouldPreloadCommentsPage} from '@/pages/comments';
import {loadGroupsPage, preloadGroupsPage, shouldPreloadGroupsPage} from '@/pages/groups';
import {loadHomePage, preloadHomePage} from '@/pages/home';
import {loadRegisterPage} from '@/pages/account/register';
import {loadReleaseEditPage, preloadReleaseEditPage} from '@/pages/release-edit';
import {loadReleaseNewPage, preloadReleaseNewPage} from '@/pages/release-new';
import {loadReleaseViewPage, preloadReleaseViewPage} from '@/pages/release/view';
import {loadSearchPage, preloadSearchPage, shouldPreloadSearchPage} from '@/pages/search';
import {loadSoftwarePage, preloadSoftwarePage, shouldPreloadSoftwarePage} from '@/pages/software';
import {SEARCH_PATH} from '@/features/search';
import {SOFTWARE_CATEGORY_ROUTE} from '@/features/software/catalog';
import {AdministratorRoute} from '@/features/user/management-access';
import {loadSoftwareEditPage, preloadSoftwareEditPage} from '@/pages/software-edit';
import {loadSoftwareNewPage} from '@/pages/software-new';
import {loadSoftwareViewPage, preloadSoftwareViewPage} from '@/pages/software-view';
import {loadVerifyEmailPage} from '@/pages/account/verify-email';
import {NotFoundError} from '@/shared/api';
import {HOME_PATH, MANAGEMENT_IMPORTS_PATH, MANAGEMENT_JOURNAL_PATH} from '@/shared/config';
import {RouteErrorBoundary} from '@/widgets/route-error';
import {AppLayout} from './AppLayout';

/** Nothing is shown while the first route preloads: the preload window is short (docs/data-loading.md). */
const nothing = () => null;

/** An address the app does not know: the not found page, under the main menu like every page. */
const unknownAddress = () => {
    throw new NotFoundError('page.not-found');
};

/**
 * Every page is its own chunk, loaded lazily. The loader stays in the main bundle, so the data calls of a
 * route start together with the download of its page, not after it (docs/data-loading.md).
 * Built anew for every router: React Router remembers a resolved lazy page on the route object itself.
 * The pages share one error boundary inside the frame with the main menu; an unknown address reaches it too.
 */
const routes = (queryClient: QueryClient): RouteObject[] => [{Component: AppLayout, HydrateFallback: nothing, children: [
    {ErrorBoundary: RouteErrorBoundary, HydrateFallback: nothing, children: [
        {path: HOME_PATH, loader: preloadHomePage(queryClient), lazy: {Component: loadHomePage}, HydrateFallback: nothing},
        ...[SOFTWARE_LIST_PATH, SOFTWARE_CATEGORY_ROUTE].map((path) => ({
            path,
            loader: preloadSoftwarePage(queryClient),
            shouldRevalidate: shouldPreloadSoftwarePage,
            lazy: {Component: loadSoftwarePage},
            HydrateFallback: nothing,
        })),
        {path: SOFTWARE_NEW_PATH, lazy: {Component: loadSoftwareNewPage}, HydrateFallback: nothing},
        {path: SOFTWARE_ROUTE, loader: preloadSoftwareViewPage(queryClient), lazy: {Component: loadSoftwareViewPage}, HydrateFallback: nothing},
        {path: SOFTWARE_EDIT_ROUTE, loader: preloadSoftwareEditPage(queryClient), lazy: {Component: loadSoftwareEditPage}, HydrateFallback: nothing},
        {path: RELEASE_NEW_ROUTE, loader: preloadReleaseNewPage(queryClient), lazy: {Component: loadReleaseNewPage}, HydrateFallback: nothing},
        {path: RELEASE_ROUTE, loader: preloadReleaseViewPage(queryClient), lazy: {Component: loadReleaseViewPage}, HydrateFallback: nothing},
        {path: RELEASE_EDIT_ROUTE, loader: preloadReleaseEditPage(queryClient), lazy: {Component: loadReleaseEditPage}, HydrateFallback: nothing},
        {
            path: AUTHORS_PATH,
            loader: preloadAuthorsPage(queryClient),
            shouldRevalidate: shouldPreloadAuthorsPage,
            lazy: {Component: loadAuthorsPage},
            HydrateFallback: nothing,
        },
        {path: AUTHOR_NEW_PATH, loader: preloadAuthorNewPage(queryClient), lazy: {Component: loadAuthorNewPage}, HydrateFallback: nothing},
        {path: AUTHOR_ROUTE, loader: preloadAuthorViewPage(queryClient), lazy: {Component: loadAuthorViewPage}, HydrateFallback: nothing},
        {path: AUTHOR_EDIT_ROUTE, loader: preloadAuthorEditPage(queryClient), lazy: {Component: loadAuthorEditPage}, HydrateFallback: nothing},
        {
            path: GROUPS_PATH,
            loader: preloadGroupsPage(queryClient),
            shouldRevalidate: shouldPreloadGroupsPage,
            lazy: {Component: loadGroupsPage},
            HydrateFallback: nothing,
        },
        {
            path: COMMENTS_PATH,
            loader: preloadCommentsPage(queryClient),
            shouldRevalidate: shouldPreloadCommentsPage,
            lazy: {Component: loadCommentsPage},
            HydrateFallback: nothing,
        },
        {path: GROUP_NEW_PATH, loader: preloadGroupNewPage(queryClient), lazy: {Component: loadGroupNewPage}, HydrateFallback: nothing},
        {path: GROUP_ROUTE, loader: preloadGroupViewPage(queryClient), lazy: {Component: loadGroupViewPage}, HydrateFallback: nothing},
        {path: GROUP_EDIT_ROUTE, loader: preloadGroupEditPage(queryClient), lazy: {Component: loadGroupEditPage}, HydrateFallback: nothing},
        {
            path: EVENTS_PATH,
            loader: preloadEventsPage(queryClient),
            shouldRevalidate: shouldPreloadEventsPage,
            lazy: {Component: loadEventsPage},
            HydrateFallback: nothing,
        },
        {path: EVENT_NEW_PATH, loader: preloadEventNewPage(queryClient), lazy: {Component: loadEventNewPage}, HydrateFallback: nothing},
        {path: EVENT_ROUTE, loader: preloadEventViewPage(queryClient), lazy: {Component: loadEventViewPage}, HydrateFallback: nothing},
        {path: EVENT_EDIT_ROUTE, loader: preloadEventEditPage(queryClient), lazy: {Component: loadEventEditPage}, HydrateFallback: nothing},
        {path: COMPO_NEW_ROUTE, loader: preloadCompoNewPage(queryClient), lazy: {Component: loadCompoNewPage}, HydrateFallback: nothing},
        {
            path: COMPO_EDIT_ROUTE,
            loader: preloadCompoEditPage(queryClient),
            shouldRevalidate: shouldPreloadCompoEditPage,
            lazy: {Component: loadCompoEditPage},
            HydrateFallback: nothing,
        },
        {path: LABEL_NEW_PATH, loader: preloadLabelNewPage(queryClient), lazy: {Component: loadLabelNewPage}, HydrateFallback: nothing},
        {path: LABEL_ROUTE, loader: preloadLabelViewPage(queryClient), lazy: {Component: loadLabelViewPage}, HydrateFallback: nothing},
        {path: LABEL_EDIT_ROUTE, loader: preloadLabelEditPage(queryClient), lazy: {Component: loadLabelEditPage}, HydrateFallback: nothing},
        {Component: AdministratorRoute, children: [
            {path: CATEGORIES_PATH, loader: preloadCategoriesPage(queryClient), lazy: {Component: loadCategoriesPage}, HydrateFallback: nothing},
            {path: CATEGORY_NEW_PATH, loader: preloadCategoryNewPage(queryClient), lazy: {Component: loadCategoryNewPage}, HydrateFallback: nothing},
            {path: CATEGORY_EDIT_ROUTE, loader: preloadCategoryEditPage(queryClient), lazy: {Component: loadCategoryEditPage}, HydrateFallback: nothing},
            {
                path: MANAGEMENT_USERS_PATH,
                loader: preloadManagementUsersPage(queryClient),
                shouldRevalidate: shouldPreloadManagementUsersPage,
                lazy: {Component: loadManagementUsersPage},
                HydrateFallback: nothing,
            },
            {path: MANAGEMENT_USER_EDIT_ROUTE, loader: preloadManagementUserEditPage(queryClient), lazy: {Component: loadManagementUserEditPage}, HydrateFallback: nothing},
            {path: GEOGRAPHY_PATH, loader: preloadManagementGeographyPage(queryClient), lazy: {Component: loadManagementGeographyPage}, HydrateFallback: nothing},
            {path: COUNTRY_NEW_PATH, lazy: {Component: loadCountryNewPage}, HydrateFallback: nothing},
            {path: COUNTRY_EDIT_ROUTE, loader: preloadCountryEditPage(queryClient), lazy: {Component: loadCountryEditPage}, HydrateFallback: nothing},
            {path: CITY_NEW_PATH, loader: preloadCityNewPage(queryClient), lazy: {Component: loadCityNewPage}, HydrateFallback: nothing},
            {path: CITY_EDIT_ROUTE, loader: preloadCityEditPage(queryClient), lazy: {Component: loadCityEditPage}, HydrateFallback: nothing},
            {path: HARDWARE_PATH, loader: preloadManagementHardwarePage(queryClient), lazy: {Component: loadManagementHardwarePage}, HydrateFallback: nothing},
            {path: HARDWARE_GROUP_NEW_PATH, lazy: {Component: loadHardwareGroupNewPage}, HydrateFallback: nothing},
            {path: HARDWARE_GROUP_EDIT_ROUTE, loader: preloadHardwareGroupEditPage(queryClient), lazy: {Component: loadHardwareGroupEditPage}, HydrateFallback: nothing},
            {path: HARDWARE_NEW_PATH, loader: preloadHardwareNewPage(queryClient), lazy: {Component: loadHardwareNewPage}, HydrateFallback: nothing},
            {path: HARDWARE_EDIT_ROUTE, loader: preloadHardwareEditPage(queryClient), lazy: {Component: loadHardwareEditPage}, HydrateFallback: nothing},
            {path: MANAGEMENT_IMPORTS_PATH, loader: preloadManagementImportsPage(queryClient), lazy: {Component: loadManagementImportsPage}, HydrateFallback: nothing},
            {
                path: MANAGEMENT_JOURNAL_PATH,
                loader: preloadManagementJournalPage(queryClient),
                shouldRevalidate: shouldPreloadManagementJournalPage,
                lazy: {Component: loadManagementJournalPage},
                HydrateFallback: nothing,
            },
        ]},
        {
            path: SEARCH_PATH,
            loader: preloadSearchPage(queryClient),
            shouldRevalidate: shouldPreloadSearchPage,
            lazy: {Component: loadSearchPage},
            HydrateFallback: nothing,
        },
        {path: REGISTER_PATH, lazy: {Component: loadRegisterPage}, HydrateFallback: nothing},
        {path: VERIFY_EMAIL_PATH, lazy: {Component: loadVerifyEmailPage}, HydrateFallback: nothing},
        {path: '*', loader: unknownAddress, Component: nothing},
    ]},
]}];

export type AppRouter = ReturnType<typeof createBrowserRouter>;

/**
 * Call once per page load: every router preloads the first route and follows the browser history.
 * Its loaders fill the query client that the app's blocks read.
 */
export function createAppRouter(queryClient: QueryClient): AppRouter {
    return createBrowserRouter(routes(queryClient));
}
