import type {ReactNode} from 'react';
import {useTranslation} from 'react-i18next';
import {useLoadingLock, useSkeleton} from '@/shared/lib/loading';
import {Badge} from '@/shared/ui/badge';
import {Inline} from '@/shared/ui/inline';
import {LoadingState} from '@/shared/ui/loading-state';
import {Panel} from '@/shared/ui/panel';
import {Skeleton} from '@/shared/ui/skeleton';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableRow} from '@/shared/ui/table';
import {Text, TextLink} from '@/shared/ui/typography';
import {hardwareEditPath, hardwareGroupEditPath} from '../config/paths';
import type {HardwareGroupItem} from '../model/hardware';
import {useHardwareGroups} from '../model/hardware-context';
import styles from './HardwareGroupsList.module.css';

/** The management table keeps hardware in group order and makes missing names visible from any interface language. */
export function HardwareGroupsList() {
    const query = useHardwareGroups();
    const skeleton = useSkeleton(query);
    const refreshing = useLoadingLock(query.isRefetching);

    if (skeleton || query.isPending) {
        return (
            <div data-testid="hardware-groups-skeleton" aria-hidden="true">
                <HardwareTable>
                    <TableBody>
                        {[1, 2, 3, 4, 5, 6].map((row) => (
                            <TableRow key={row}>
                                <TableCell><Skeleton className={styles.cell}/></TableCell>
                                <TableCell><Skeleton className={styles.cell}/></TableCell>
                                <TableCell><Skeleton className={styles.cell}/></TableCell>
                                <TableCell><Skeleton className={styles.cell}/></TableCell>
                            </TableRow>
                        ))}
                    </TableBody>
                </HardwareTable>
            </div>
        );
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    return (
        <LoadingState loading={refreshing}>
            <HardwareTable>
                {query.data.map((group) => <GroupRows key={group.code} group={group}/>)}
            </HardwareTable>
        </LoadingState>
    );
}

function HardwareTable({children}: {readonly children: ReactNode}) {
    const {t} = useTranslation();
    return (
        <Panel variant="flat" contentBleed>
            <Table label={t('pages.hardware')}>
                <TableHead>
                    <TableRow>
                        <TableHeaderCell>{t('pages.hardware')}</TableHeaderCell>
                        <TableHeaderCell>{t('hardware.group')}</TableHeaderCell>
                        <TableHeaderCell>{t('hardware.platforms')}</TableHeaderCell>
                        <TableHeaderCell>{t('hardware.translations')}</TableHeaderCell>
                    </TableRow>
                </TableHead>
                {children}
            </Table>
        </Panel>
    );
}

function GroupRows({group}: {readonly group: HardwareGroupItem}) {
    const {t, i18n} = useTranslation();
    const groupLink = <TextLink href={hardwareGroupEditPath(group.code)} tone="muted-link">{group.name}</TextLink>;

    if (group.hardware.length === 0) {
        return (
            <TableBody>
                <TableRow>
                    <TableCell><Text variant="bodySm" tone="muted">{t('hardware.emptyGroup')}</Text></TableCell>
                    <TableCell>{groupLink}</TableCell>
                    <TableCell/>
                    <TableCell/>
                </TableRow>
            </TableBody>
        );
    }

    const languageNames = new Intl.DisplayNames(i18n.resolvedLanguage, {type: 'language'});
    const languageList = new Intl.ListFormat(i18n.resolvedLanguage);

    return (
        <TableBody>
            {group.hardware.map((item) => {
                const incomplete = item.missingLanguages.length > 0;
                const status = incomplete
                    ? t('hardware.missingTranslations', {languages: languageList.format(item.missingLanguages.map((code) => languageNames.of(code) ?? code))})
                    : t('hardware.allTranslations');

                return (
                    <TableRow key={item.code} tone={incomplete ? 'warning' : 'default'}>
                        <TableCell><TextLink href={hardwareEditPath(item.code)}>{item.name}</TextLink></TableCell>
                        <TableCell>{groupLink}</TableCell>
                        <TableCell>
                            <Inline as="ul" gap="xs" wrap>
                                {item.platforms.map((platform) => (
                                    <li key={platform.code}><Badge variant="secondary">{platform.name}</Badge></li>
                                ))}
                            </Inline>
                        </TableCell>
                        <TableCell><Text variant="bodySm" tone={incomplete ? 'strong' : 'muted'}>{status}</Text></TableCell>
                    </TableRow>
                );
            })}
        </TableBody>
    );
}
