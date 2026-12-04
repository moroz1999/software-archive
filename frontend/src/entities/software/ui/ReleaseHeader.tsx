import {useTranslation} from 'react-i18next';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {TableHead, TableHeaderCell, TableRow, type TableSort} from '@/shared/ui/table';
import styles from './ReleaseHeader.module.css';

export type SortField = 'title' | 'date';

export interface Sort {
    readonly field: SortField;
    readonly direction: Exclude<TableSort, 'none'>;
}

interface ReleaseHeaderProps {
    readonly withActions: boolean;
    readonly loading?: boolean;
    /** Absent in the skeleton: nothing to sort yet. */
    readonly sort?: Sort | null;
    readonly onSort?: (field: SortField) => void;
}

/** The columns, the same over the data and over its skeleton; the widths are fixed so neither moves the other. Loading, bones stand for their names. */
export function ReleaseHeader({withActions, loading = false, sort = null, onSort}: ReleaseHeaderProps) {
    const {t} = useTranslation();
    const name = (text: string) => (loading ? <TextSkeleton variant="inherit" width="xs"/> : text);
    return (
        <TableHead>
            <TableRow>
                <TableHeaderCell {...sortProps(sort, 'title', onSort)}>{name(t('fields.title'))}</TableHeaderCell>
                <TableHeaderCell align="center" className={styles.dateColumn} {...sortProps(sort, 'date', onSort)}>{name(t('fields.releaseDate'))}</TableHeaderCell>
                <TableHeaderCell align="center" className={styles.versionColumn}>{name(t('fields.version'))}</TableHeaderCell>
                <TableHeaderCell className={styles.typeColumn}>{name(t('fields.type'))}</TableHeaderCell>
                <TableHeaderCell className={styles.hardwareColumn}>{name(t('fields.hardware'))}</TableHeaderCell>
                <TableHeaderCell className={styles.creditsColumn}>{name(t('fields.credits'))}</TableHeaderCell>
                <TableHeaderCell className={styles.archiveColumn}>{name(t('release.archive'))}</TableHeaderCell>
                {withActions && <TableHeaderCell/>}
            </TableRow>
        </TableHead>
    );
}

function sortProps(sort: Sort | null, field: SortField, onSort: ((field: SortField) => void) | undefined) {
    if (onSort === undefined) {
        return {};
    }
    return {
        sort: sortOf(sort, field),
        onSort: () => {
            onSort(field);
        },
    };
}

function sortOf(sort: Sort | null, field: SortField): TableSort {
    return sort?.field === field ? sort.direction : 'none';
}
