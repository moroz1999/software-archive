import {type SyntheticEvent, useState} from 'react';
import {useTranslation} from 'react-i18next';
import type {components} from '@/shared/api';
import {momentText} from '@/shared/lib/i18n';
import {useSkeleton} from '@/shared/lib/loading';
import {Button} from '@/shared/ui/button';
import {FormField} from '@/shared/ui/form';
import {Inline} from '@/shared/ui/inline';
import {Input} from '@/shared/ui/input';
import {LoadingState} from '@/shared/ui/loading-state';
import {Pagination} from '@/shared/ui/pagination';
import {Select} from '@/shared/ui/select';
import {Stack} from '@/shared/ui/stack';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableRow, TableSkeleton} from '@/shared/ui/table';
import {Text, TextLink} from '@/shared/ui/typography';
import {entryHref} from '../model/entry-href';
import {useJournal} from '../model/journal-context';
import {JOURNAL_ENTRY_TYPES, journalHref} from '../model/journal-filter';
import styles from './Journal.module.css';

/** A whole page of the journal (docs/data-loading.md). */
const SKELETON_ROWS = 20;

type Action = components['schemas']['JournalEntryDto'];
type Entry = components['schemas']['JournalEntryDto.EntryDto'];

/** The journal of the archive with its search and pages, inside a JournalProvider (docs/features/journal.md). */
export function Journal() {
    const {filter} = useJournal();
    return (
        <Stack gap="lg">
            {/* A new search in the address starts the fields anew. */}
            <Search key={`${filter.user ?? ''} ${filter.type ?? ''}`}/>
            <Actions/>
        </Stack>
    );
}

/** The search of a user, sent with its button, and the kind of entries, applied when chosen. */
function Search() {
    const {t} = useTranslation();
    const {filter, changing, show} = useJournal();
    const [typed, setTyped] = useState(filter.user ?? '');
    const user = () => {
        const trimmed = typed.trim();
        return trimmed === '' ? null : trimmed;
    };
    const onSubmit = (event: SyntheticEvent) => {
        event.preventDefault();
        show({...filter, user: user(), page: 0});
    };
    return (
        <form noValidate onSubmit={onSubmit} role="search">
            <Inline gap="sm" align="end" wrap>
                <FormField label={t('journal.user')}>
                    {(control) => (
                        <Input id={control.id} type="search" value={typed} onChange={setTyped} placeholder={t('journal.userPlaceholder')}/>
                    )}
                </FormField>
                <Button type="submit" disabled={changing}>{t('journal.find')}</Button>
                <FormField label={t('journal.entry')}>
                    {(control) => (
                        <Select
                            id={control.id}
                            value={filter.type ?? ''}
                            placeholder={t('journal.allEntries')}
                            options={JOURNAL_ENTRY_TYPES.map((type) => ({value: type, label: t(`journal.types.${type}`)}))}
                            disabled={changing}
                            onChange={(value) => {
                                show({user: user(), type: JOURNAL_ENTRY_TYPES.find((type) => type === value) ?? null, page: 0});
                            }}
                        />
                    )}
                </FormField>
            </Inline>
        </form>
    );
}

function Actions() {
    const {t} = useTranslation();
    const {filter, actions, changing} = useJournal();
    const skeleton = useSkeleton(actions);

    if (skeleton || actions.isPending) {
        return (
            <div data-testid="journal-skeleton" aria-hidden="true">
                <TableSkeleton label={t('pages.journal')} columns={5} rows={SKELETON_ROWS}/>
            </div>
        );
    }
    if (actions.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (actions.data.content.length === 0) {
        return <Text tone="muted">{t('journal.none')}</Text>;
    }
    return (
        <LoadingState loading={changing}>
            <Stack gap="lg">
                <Table label={t('pages.journal')}>
                    <TableHead>
                        <TableRow>
                            <TableHeaderCell>{t('journal.columns.at')}</TableHeaderCell>
                            <TableHeaderCell>{t('journal.columns.user')}</TableHeaderCell>
                            <TableHeaderCell>{t('journal.columns.action')}</TableHeaderCell>
                            <TableHeaderCell>{t('journal.columns.subject')}</TableHeaderCell>
                            <TableHeaderCell>{t('journal.columns.target')}</TableHeaderCell>
                            <TableHeaderCell/>
                        </TableRow>
                    </TableHead>
                    <TableBody>
                        {actions.data.content.map((action, index) => (
                            // Actions have no ids in the contract; a page is replaced whole.
                            <ActionRow key={index} action={action}/>
                        ))}
                    </TableBody>
                </Table>
                <Pagination
                    page={actions.data.page.number}
                    totalPages={actions.data.page.totalPages}
                    hrefOf={(page) => journalHref({...filter, page})}
                    disabled={changing}
                />
            </Stack>
        </LoadingState>
    );
}

/** One action, with what it was done with shown on demand under it. */
function ActionRow({action}: {readonly action: Action}) {
    const {t, i18n} = useTranslation();
    const [open, setOpen] = useState(false);
    return (
        <>
            <TableRow>
                <TableCell>{momentText(action.at, i18n.language)}</TableCell>
                <TableCell>{action.user ?? <Text as="span" tone="muted">{t('journal.deletedAccount')}</Text>}</TableCell>
                <TableCell>{t(`journal.actions.${action.action}`)}</TableCell>
                <TableCell><EntryName entry={action.subject} other={action.target}/></TableCell>
                <TableCell>{action.target !== null && <EntryName entry={action.target} other={action.subject}/>}</TableCell>
                <TableCell align="end">
                    <Button size="sm" color="outlined" onClick={() => {
                        setOpen((shown) => !shown);
                    }}>
                        {t('journal.parameters')}
                    </Button>
                </TableCell>
            </TableRow>
            {open && (
                <TableRow>
                    <TableCell colSpan={6}>
                        <pre className={styles.parameters}>{JSON.stringify(action.parameters, null, 2)}</pre>
                    </TableCell>
                </TableRow>
            )}
        </>
    );
}

/** The name of an entry, a link to it while it is there. */
function EntryName({entry, other}: {readonly entry: Entry; readonly other: Entry | null}) {
    const {t} = useTranslation();
    if (entry.title === null) {
        return <Text as="span" tone="muted">{t(`journal.deleted.${entry.type}`)}</Text>;
    }
    const href = entryHref(entry, other);
    return href === null ? <Text as="span">{entry.title}</Text> : <TextLink href={href}>{entry.title}</TextLink>;
}
