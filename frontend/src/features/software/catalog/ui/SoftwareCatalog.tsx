import {useEffect, useState} from 'react';
import {useTranslation} from 'react-i18next';
import type {CategoryNode} from '@/entities/categories';
import {type SoftwareCardComponent, SoftwareCardSkeleton, softwarePath} from '@/entities/software';
import {useSkeleton} from '@/shared/lib/loading';
import {CardGrid} from '@/shared/ui/card-grid';
import {FormField} from '@/shared/ui/form';
import {Inline} from '@/shared/ui/inline';
import {Input} from '@/shared/ui/input';
import {LoadingState} from '@/shared/ui/loading-state';
import {Pagination} from '@/shared/ui/pagination';
import {Select} from '@/shared/ui/select';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {SidebarLayout} from '@/shared/ui/sidebar-layout';
import {Stack} from '@/shared/ui/stack';
import {Text, TextLink} from '@/shared/ui/typography';
import {Tree, type TreeItem, TreeSkeleton} from '@/shared/ui/tree';
import {branchTo} from '../lib/category-branch';
import {catalogHref} from '../model/catalog-filter';
import {useSoftwareCatalog} from '../model/software-catalog-context';
import {HardwareFilter} from './HardwareFilter';
import styles from './SoftwareCatalog.module.css';

/** A whole page of the catalog, and about as many categories as there are at the top of the tree (docs/data-loading.md). */
const SKELETON_CARDS = Array.from({length: 30}, (_, index) => index);
const SKELETON_CATEGORIES = 6;

/** How long the keyword waits for the visitor to stop typing before it is looked for. */
const KEYWORD_DELAY_MS = 300;

/** The software catalog: the categories to go through beside the keyword, the filters, the cards and the pages; inside a SoftwareCatalogProvider. */
export interface SoftwareCatalogProps {
    readonly Card: SoftwareCardComponent;
}

export function SoftwareCatalog({Card}: SoftwareCatalogProps) {
    return (
        <SidebarLayout aside={<Categories/>}>
            <Stack gap="lg">
                <Filters/>
                <Cards Card={Card}/>
            </Stack>
        </SidebarLayout>
    );
}

function trimmed(text: string): string | null {
    const keyword = text.trim();
    return keyword === '' ? null : keyword;
}

/**
 * The keyword is looked for once the visitor stops typing; another keyword of the address replaces the typed one. Never
 * locked, so a pause in the middle of a word does not take the field away.
 */
function KeywordFilter() {
    const {t} = useTranslation();
    const {filter, show} = useSoftwareCatalog();
    const [text, setText] = useState(filter.keyword ?? '');
    const [shown, setShown] = useState(filter.keyword);
    if (shown !== filter.keyword) {
        setShown(filter.keyword);
        if (trimmed(text) !== filter.keyword) {
            setText(filter.keyword ?? '');
        }
    }

    useEffect(() => {
        const keyword = trimmed(text);
        if (keyword === filter.keyword) {
            return undefined;
        }
        const timer = setTimeout(() => {
            show({...filter, keyword, page: 0});
        }, KEYWORD_DELAY_MS);
        return () => {
            clearTimeout(timer);
        };
    }, [text, filter, show]);

    return (
        <FormField label={t('filters.search')} className={styles.filter}>
            {(control) => <Input id={control.id} type="search" value={text} onChange={setText}/>}
        </FormField>
    );
}

/** A value of a filter, a year or a code, with its count. */
interface Counted<T> {
    readonly value: T;
    readonly count: number;
}

/** The values of a filter with their counts, the chosen one kept even when it leaves nothing. */
function withChosen<T>(counts: readonly Counted<T>[], chosen: T | null): readonly Counted<T>[] {
    return chosen === null || counts.some((count) => count.value === chosen) ? counts : [{value: chosen, count: 0}, ...counts];
}

function Filters() {
    const {t} = useTranslation();
    const {filter, catalog, countries, cities, changing, show} = useSoftwareCatalog();
    const facets = catalog.data?.facets;
    const years = [...withChosen(facets?.years ?? [], filter.year)].sort((a, b) => a.value - b.value);
    const names = new Map((countries.data ?? []).map((country) => [country.id, country.name]));
    const countryOptions = withChosen(facets?.countries ?? [], filter.country).flatMap(({value, count}) => {
        const name = names.get(value);
        return name === undefined ? [] : [{value, label: t('filters.withCount', {label: name, count})}];
    });
    // Only the cities of the chosen country: the counts of the others are of software also made elsewhere.
    const cityNames = new Map((cities.data ?? []).map((city) => [city.id, city.name]));
    const cityOptions = filter.country === null ? [] : withChosen(facets?.cities ?? [], filter.city).flatMap(({value, count}) => {
        const name = cityNames.get(value);
        return name === undefined ? [] : [{value, label: t('filters.withCount', {label: name, count})}];
    });
    return (
        <Inline gap="md" align="end" wrap>
            <KeywordFilter/>
            <FormField label={t('filters.year')} className={styles.filter}>
                {(control) => (
                    <Select
                        id={control.id}
                        value={filter.year === null ? '' : String(filter.year)}
                        onChange={(value) => {
                            show({...filter, year: value === '' ? null : Number(value), page: 0});
                        }}
                        options={years.map(({value, count}) => ({value: String(value), label: t('filters.withCount', {label: value, count})}))}
                        placeholder={t('filters.anyYear')}
                        disabled={changing || facets === undefined}
                    />
                )}
            </FormField>
            <FormField label={t('filters.country')} className={styles.filter}>
                {(control) => (
                    <Select
                        id={control.id}
                        value={filter.country ?? ''}
                        onChange={(value) => {
                            show({...filter, country: value === '' ? null : value, city: null, page: 0});
                        }}
                        options={countryOptions}
                        placeholder={t('filters.anyCountry')}
                        disabled={changing || facets === undefined || countries.data === undefined}
                    />
                )}
            </FormField>
            <FormField label={t('filters.city')} className={styles.filter}>
                {(control) => (
                    <Select
                        id={control.id}
                        value={filter.city ?? ''}
                        onChange={(value) => {
                            show({...filter, city: value === '' ? null : value, page: 0});
                        }}
                        options={cityOptions}
                        placeholder={t('filters.anyCity')}
                        disabled={changing || facets === undefined || filter.country === null || cities.data === undefined}
                    />
                )}
            </FormField>
            <HardwareFilter/>
            <FormField label={t('filters.order')} className={styles.filter}>
                {(control) => (
                    <Select
                        id={control.id}
                        value={filter.order}
                        onChange={(value) => {
                            show({...filter, order: value === 'rating' ? 'rating' : 'title', page: 0});
                        }}
                        options={[
                            {value: 'title', label: t('filters.orderByTitle')},
                            {value: 'rating', label: t('filters.orderByRating')},
                        ]}
                        disabled={changing}
                    />
                )}
            </FormField>
        </Inline>
    );
}

interface CategoryRows {
    readonly hrefOf: (node: CategoryNode | null) => string;
    readonly current: string | null;
    readonly changing: boolean;
    /** The software of each category in the result, by its id; a category missing has none. */
    readonly counts: ReadonlyMap<string, number>;
}

function toItem(node: CategoryNode, rows: CategoryRows): TreeItem {
    return {
        id: node.id,
        name: node.title,
        content: (
            <Inline as="span" gap="xs" align="baseline">
                <CategoryLink href={rows.hrefOf(node)} current={node.id === rows.current} changing={rows.changing}>{node.title}</CategoryLink>
                <Text as="span" variant="caption" tone="muted">{rows.counts.get(node.id) ?? 0}</Text>
            </Inline>
        ),
        children: node.children.map((child) => toItem(child, rows)),
    };
}

/** A category of the tree; locked, it is shown but leads nowhere. */
function CategoryLink({href, current, changing, children}: {readonly href: string; readonly current: boolean; readonly changing: boolean; readonly children: string}) {
    return changing
        ? <Text as="span" tone={current ? 'strong' : 'muted'}>{children}</Text>
        : <TextLink href={href} current={current} preventScrollReset>{children}</TextLink>;
}

/**
 * The way through the catalog: the whole category tree, folded but for the path to the current category. A category
 * keeps the keyword and the filters and starts from the first page. Beside it, dimmed, the software it would show by
 * them, its subtree included.
 */
function Categories() {
    const {t} = useTranslation();
    const {filter, categories, catalog, changing} = useSoftwareCatalog();
    const skeleton = useSkeleton(categories);
    if (skeleton || categories.isPending) {
        return (
            <div data-testid="catalog-categories-skeleton">
                <Stack gap="sm">
                    <TextSkeleton/>
                    <TreeSkeleton rows={SKELETON_CATEGORIES}/>
                </Stack>
            </div>
        );
    }
    if (categories.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    const tree = categories.data;
    const hrefOf = (node: CategoryNode | null) => catalogHref({...filter, category: node?.id ?? null, page: 0});
    const path = filter.category === null ? [] : branchTo(tree, filter.category).map((node) => node.id);
    const counts = new Map((catalog.data?.facets.categories ?? []).map(({value, count}) => [value, count]));
    return (
        <nav aria-label={t('navigation.categories')}>
            <Stack gap="sm">
                <CategoryLink href={hrefOf(null)} current={filter.category === null} changing={changing}>{t('filters.allCategories')}</CategoryLink>
                <Tree
                    items={tree.map((node) => toItem(node, {hrefOf, current: filter.category, changing, counts}))}
                    ariaLabel={t('navigation.categories')}
                    expandLabel={(name) => t('category.expand', {name})}
                    collapseLabel={(name) => t('category.collapse', {name})}
                    initiallyExpanded={path}
                />
            </Stack>
        </nav>
    );
}

function Cards({Card}: SoftwareCatalogProps) {
    const {t} = useTranslation();
    const {filter, catalog, changing} = useSoftwareCatalog();
    const skeleton = useSkeleton(catalog);

    if (skeleton || catalog.isPending) {
        return (
            <div data-testid="software-catalog-skeleton">
                <CardGrid>
                    {SKELETON_CARDS.map((card) => <li key={card}><SoftwareCardSkeleton/></li>)}
                </CardGrid>
            </div>
        );
    }
    if (catalog.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    const {content, page} = catalog.data;
    if (content.length === 0) {
        return <Text tone="muted">{t('empty.nothingFound')}</Text>;
    }
    return (
        <LoadingState loading={changing}>
            <Stack gap="lg">
                <CardGrid>
                    {content.map((software) => (
                        <li key={software.id}>
                            <Card software={software} href={softwarePath(software.id)}/>
                        </li>
                    ))}
                </CardGrid>
                <Pagination page={page.number} totalPages={page.totalPages} hrefOf={(number) => catalogHref({...filter, page: number})} disabled={changing}/>
            </Stack>
        </LoadingState>
    );
}
