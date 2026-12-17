import type {ReactNode} from 'react';
import {useTranslation} from 'react-i18next';
import {type CommentTarget, CommentThread, CommentThreadProvider} from '@/features/comment/thread';
import {EntryHistory, EntryHistoryProvider, type JournaledEntry} from '@/features/journal/entry-history';
import {HardwareList, fileSizeText, releaseDateText, releaseEditPath, type ReleaseFile, releaseFileContentPath, type ReleaseFileKind, releaseFileRows, ReleaseFilesProvider, ScreenshotsProvider, type SoftwareCredit, SoftwareCreditList, SoftwareDetailsProvider, softwarePath, SoftwareReleasesProvider, SoftwareScreenshots, useSoftwareDetails, useReleaseFiles, useSoftwareReleases} from '@/entities/software';
import {authorPath} from '@/entities/authors';
import {groupPath} from '@/entities/groups';
import {labelPath} from '@/entities/labels';
import {PlayReleaseButton} from '@/features/release/play';
import {ReparseReleaseFilesButton} from '@/features/release/reparse-files';
import {ViewTextFileButton} from '@/features/release/view-text';
import {softwareBreadcrumbs} from '@/features/software/catalog';
import {EditScreenshotsProvider, MoveScreenshotButtons, ScreenshotsChangeError} from '@/features/software/screenshots';
import {NotFoundError} from '@/shared/api';
import {useSkeleton} from '@/shared/lib/loading';
import {useInViewport} from '@/shared/lib/screen';
import {Button} from '@/shared/ui/button';
import {PopoverMenu, PopoverMenuItem} from '@/shared/ui/popover-menu';
import {Badge} from '@/shared/ui/badge';
import {AdditionNote} from '@/shared/ui/addition-note';
import {ArchiveIcon, DownloadIcon, FileIcon, FolderIcon} from '@/shared/ui/icon';
import {Inline} from '@/shared/ui/inline';
import {PageLayout} from '@/shared/ui/page-layout';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {Text, TextLink} from '@/shared/ui/typography';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableIndent, TableRow} from '@/shared/ui/table';
import {ReleaseFilesSkeleton} from './ReleaseFilesSkeleton';
import {ReleaseViewSkeleton} from './ReleaseViewSkeleton';

export interface ReleaseViewProps {
    readonly softwareId: string;
    readonly releaseId: string;
}

/** One release in the context of the software it belongs to. */
export function ReleaseView({softwareId, releaseId}: ReleaseViewProps) {
    return (
        <SoftwareDetailsProvider key={`${softwareId}:${releaseId}`} id={softwareId}>
            <SoftwareReleasesProvider id={softwareId} enabled>
                <LoadedView softwareId={softwareId} releaseId={releaseId}/>
            </SoftwareReleasesProvider>
        </SoftwareDetailsProvider>
    );
}

function LoadedView({softwareId, releaseId}: ReleaseViewProps) {
    const {t} = useTranslation();
    const software = useSoftwareDetails();
    const releases = useSoftwareReleases();
    const softwareSkeleton = useSkeleton(software);
    const release = releases.data?.find((item) => item.id === releaseId);
    // The cached list may predate the release. Wait for the refresh before checking for a missing release.
    const releasePending = releases.isPending || (release === undefined && releases.fetchStatus !== 'idle');
    const releasesSkeleton = useSkeleton({isPending: releasePending, isFetching: releases.isFetching});

    if (softwareSkeleton || releasesSkeleton || software.isPending) {
        return (
            <PageLayout title={<TextSkeleton variant="inherit" width="lg"/>} breadcrumbs="loading">
                <div data-testid="release-view-skeleton" aria-hidden="true"><ReleaseViewSkeleton/></div>
            </PageLayout>
        );
    }
    if (software.isLoadingError || (release === undefined && releases.isError)) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    if (release === undefined) {
        throw new NotFoundError('release.not-found');
    }
    const lines = release.description?.split('\n').filter((line) => line.trim() !== '') ?? [];
    return (
        <ReleaseFilesProvider softwareId={softwareId} releaseId={releaseId} enabled={release.archive != null}>
            <PageLayout
                title={release.title}
                tabTitle={`${release.title} (${software.data.platform.name})`}
                breadcrumbs={[...softwareBreadcrumbs(software.data, t('pages.software')), {label: release.title}]}
                menu={release.canChange ? (
                    <PopoverMenu label={t('actions.menu')}>
                        <PopoverMenuItem href={releaseEditPath(softwareId, releaseId)}>{t('actions.edit')}</PopoverMenuItem>
                    </PopoverMenu>
                ) : undefined}
            >
                <Stack gap="xl">
                <Stack gap="lg">
                    <Section label={t('release.software')}>
                        <Text><TextLink href={softwarePath(softwareId)}>{software.data.title}</TextLink></Text>
                    </Section>
                    {release.releaseDate !== null && (
                        <Section label={t('fields.releaseDate')}>
                            <Text>{releaseDateText(release.releaseDate)}</Text>
                        </Section>
                    )}
                    {release.version !== null && <Section label={t('fields.version')}><Text>{release.version}</Text></Section>}
                    <Section label={t('fields.type')}><Text>{t(`release.types.${release.type}`)}</Text></Section>
                    {release.archive != null && (
                        <>
                            <Section label={t('release.archive')}>
                                <Stack gap="xs" align="start">
                                    <Text>{release.archive.fileName}</Text>
                                    <Text variant="bodySm" tone="muted">{fileSizeText(release.archive.size)}</Text>
                                    <Inline gap="sm" wrap>
                                        <PlayReleaseButton softwareId={softwareId} release={release} screenshotsOf={release.canChange ? 'release' : undefined}/>
                                        <Button href={release.archive.url} target="_self" color={release.launch == null ? 'primary' : 'secondary'}>{t('release.downloadArchive')}</Button>
                                    </Inline>
                                </Stack>
                            </Section>
                            <ReleaseFileStructure softwareId={softwareId} releaseId={releaseId} canChange={release.canChange}/>
                        </>
                    )}
                    {release.hardware.length > 0 && (
                        <Stack as="section" gap="xs" ariaLabel={t('fields.hardware')}>
                            <Text variant="label" tone="muted">{t('fields.hardware')}</Text>
                            <HardwareList hardware={release.hardware}/>
                        </Stack>
                    )}
                    {release.credits.length > 0 && (
                        <Section label={t('fields.credits')}>
                            <SoftwareCreditList credits={release.credits} creditHref={creditHref}/>
                        </Section>
                    )}
                    {lines.length > 0 && (
                        <Stack gap="sm">
                            {lines.map((line, index) => <Text key={index}>{line}</Text>)}
                        </Stack>
                    )}
                </Stack>
                    <ReleaseScreenshots softwareId={softwareId} releaseId={releaseId} title={release.title} canChange={release.canChange}/>
                    <AdditionNote addition={release.added}/>
                    <Comments target={{type: 'release', id: releaseId}}/>
                    <History entry={{type: 'release', id: releaseId}}/>
                </Stack>
            </PageLayout>
        </ReleaseFilesProvider>
    );
}

function ReleaseFileStructure({softwareId, releaseId, canChange}: ReleaseViewProps & {readonly canChange: boolean}) {
    const {t} = useTranslation();
    const files = useReleaseFiles();
    const skeleton = useSkeleton(files);
    if (skeleton || files.isPending) {
        return <ReleaseFilesSkeleton/>;
    }
    if (files.isLoadingError) {
        return null;
    }
    return (
        <Section label={t('release.fileStructure')}>
            <ReleaseFileTable softwareId={softwareId} releaseId={releaseId} root={files.data}/>
            {canChange && <ReparseReleaseFilesButton softwareId={softwareId} releaseId={releaseId}/>}
        </Section>
    );
}

/** What the release file holds, every level at once: a row for the file itself and for each file and folder inside. */
function ReleaseFileTable({softwareId, releaseId, root}: ReleaseViewProps & {readonly root: ReleaseFile | null}) {
    const {t} = useTranslation();
    if (root === null) {
        return <Text tone="muted">{t('release.structurePending')}</Text>;
    }
    if (root.unreadable) {
        return <Text tone="muted">{t('release.fileUnreadable')}</Text>;
    }
    const rows = releaseFileRows(root);
    return (
        <Stack gap="xs">
            <Text variant="bodySm" tone="muted">{t('release.fileCount', {count: rows.length})}</Text>
            <Table label={t('release.fileStructure')}>
                <TableHead>
                    <TableRow>
                        <TableHeaderCell>{t('release.fileName')}</TableHeaderCell>
                        <TableHeaderCell align="end">{t('release.fileSize')}</TableHeaderCell>
                        <TableHeaderCell>{t('release.fileType')}</TableHeaderCell>
                        <TableHeaderCell/>
                    </TableRow>
                </TableHead>
                <TableBody>
                    {rows.map(({file, depth, kind, extension}) => (
                        <TableRow key={file.id}>
                            <TableCell>
                                <Inline gap="xs" align="center" wrap={false}>
                                    <TableIndent depth={depth}/>
                                    {FILE_ICONS[kind]}
                                    <Text as="span" variant="mono" tone={kind === 'file' ? 'inherit' : 'strong'}>{file.name}</Text>
                                    {file.executable && <Badge variant="secondary">{t('release.executable')}</Badge>}
                                </Inline>
                            </TableCell>
                            <TableCell align="end">{file.size === null ? null : fileSizeText(file.size)}</TableCell>
                            <TableCell>{kind === 'file' ? extension : t(`release.fileKinds.${kind}`)}</TableCell>
                            <TableCell align="end">
                                {!file.directory && (
                                    <Inline gap="xs" justify="end" wrap={false}>
                                        <ViewTextFileButton softwareId={softwareId} releaseId={releaseId} file={file}/>
                                        <Button size="xs" color="transparent" href={releaseFileContentPath(softwareId, releaseId, file.id)} target="_self">
                                            <DownloadIcon/>{t('release.downloadFile')}
                                        </Button>
                                    </Inline>
                                )}
                            </TableCell>
                        </TableRow>
                    ))}
                </TableBody>
            </Table>
        </Stack>
    );
}

const FILE_ICONS: Readonly<Record<ReleaseFileKind, ReactNode>> = {folder: <FolderIcon/>, archive: <ArchiveIcon/>, file: <FileIcon/>};

/** Where a credited name leads: the person or the group, a label to its own page. */
function creditHref(credit: SoftwareCredit): string | null {
    if (credit.type === 'author-label' || credit.type === 'group-label') {
        return labelPath(credit.id);
    }
    if (credit.ownerId === null) {
        return null;
    }
    return credit.type === 'author' ? authorPath(credit.ownerId) : groupPath(credit.ownerId);
}

function Section({label, children}: {readonly label: string; readonly children: ReactNode}) {
    return (
        <Stack gap="xs">
            <Text variant="label" tone="muted">{label}</Text>
            {children}
        </Stack>
    );
}

/** Whoever may change the release moves its screenshots right on their thumbnails. */
function ReleaseScreenshots({softwareId, releaseId, title, canChange}: ReleaseViewProps & {readonly title: string; readonly canChange: boolean}) {
    const [ref, visible] = useInViewport();
    return (
        <ScreenshotsProvider softwareId={softwareId} releaseId={releaseId} enabled={visible}>
            {canChange ? (
                <EditScreenshotsProvider softwareId={softwareId} releaseId={releaseId} enabled={visible}>
                    <SoftwareScreenshots title={title} viewportRef={ref} controls={(index) => <MoveScreenshotButtons index={index}/>} note={<ScreenshotsChangeError/>}/>
                </EditScreenshotsProvider>
            ) : <SoftwareScreenshots title={title} viewportRef={ref}/>}
        </ScreenshotsProvider>
    );
}

/** The discussion of the release, asked for once the block comes into view. */
function Comments({target}: {readonly target: CommentTarget}) {
    const [ref, visible] = useInViewport();
    return <CommentThreadProvider target={target} enabled={visible}><CommentThread viewportRef={ref}/></CommentThreadProvider>;
}

/** Who touched the entry, when and how, asked for once the block comes into view. */
function History({entry}: {readonly entry: JournaledEntry}) {
    const [ref, visible] = useInViewport();
    return <EntryHistoryProvider entry={entry} enabled={visible}><EntryHistory viewportRef={ref}/></EntryHistoryProvider>;
}
