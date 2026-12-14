import {Fragment, type ReactNode, type Ref, useId} from 'react';
import {useTranslation} from 'react-i18next';
import {type CommentTarget, CommentThread, CommentThreadProvider} from '@/features/comment/thread';
import {EntryHistory, EntryHistoryProvider, type JournaledEntry} from '@/features/journal/entry-history';
import {authorPath} from '@/entities/authors';
import {labelPath} from '@/entities/labels';
import {SoftwareCompoEntriesProvider, SoftwareCompoResults} from '@/entities/events';
import {groupPath} from '@/entities/groups';
import {CompilationProgramsProvider, HardwareList, releaseDateText, releaseEditPath, releaseYear, releaseNewPath, type SoftwareCategory, type SoftwareCredit, type SoftwareDetails, SoftwareDetailsProvider, type SoftwareLineage, softwareEditPath, softwarePath, type SoftwareProgram, SoftwareCardSkeleton, SoftwareCreditList, SoftwareReleases, SoftwareReleasesProvider, ManualsProvider, SoftwareManuals, type Gallery, SoftwareScreenshots, ScreenshotsProvider, useCompilationPrograms, useSoftwareDetails, useSoftwareReleases} from '@/entities/software';
import {PlayReleaseButton} from '@/features/release/play';
import {catalogHrefOf, softwareBreadcrumbs} from '@/features/software/catalog';
import {EditScreenshotsProvider, MoveScreenshotButtons, ScreenshotsChangeError} from '@/features/software/screenshots';
import {SoftwareCard, SoftwareRating, SoftwareRatingProvider, SoftwareVotes, SoftwareVotesProvider} from '@/features/software/vote';
import {useInViewport} from '@/shared/lib/screen';
import {Button} from '@/shared/ui/button';
import {CardGrid} from '@/shared/ui/card-grid';
import {PopoverMenu, PopoverMenuItem} from '@/shared/ui/popover-menu';
import {Chip} from '@/shared/ui/chip';
import {Inline} from '@/shared/ui/inline';
import {LoadingState} from '@/shared/ui/loading-state';
import {AdditionNote} from '@/shared/ui/addition-note';
import {PageLayout} from '@/shared/ui/page-layout';
import {TextSkeleton} from '@/shared/ui/skeleton';
import {Stack} from '@/shared/ui/stack';
import {Heading, Text, TextLink} from '@/shared/ui/typography';
import {ReleasesBlockSkeleton} from './ReleasesBlockSkeleton';
import {SoftwareViewSkeleton} from './SoftwareViewSkeleton';
import {useSkeleton} from '@/shared/lib/loading';
import {useAbility} from '@/entities/users';

export interface SoftwareViewProps {
    readonly id: string;
}

/** The page of one software: its title over everything known about it, its screenshots and its releases below. */
export function SoftwareView({id}: SoftwareViewProps) {
    return (
        <SoftwareDetailsProvider key={id} id={id}>
            <LoadedView id={id}/>
        </SoftwareDetailsProvider>
    );
}

function LoadedView({id}: SoftwareViewProps) {
    const {t} = useTranslation();
    const query = useSoftwareDetails();
    const skeleton = useSkeleton(query);

    if (skeleton || query.isPending) {
        return (
            <PageLayout title={<TextSkeleton variant="inherit" width="lg"/>} breadcrumbs="loading">
                <div data-testid="software-view-skeleton" aria-hidden="true"><SoftwareViewSkeleton/></div>
            </PageLayout>
        );
    }
    if (query.isLoadingError) {
        // The error dialog shows why it failed (docs/error-handling.md).
        return null;
    }
    return (
        <PageLayout title={query.data.title} tabTitle={`${query.data.title} (${query.data.platform.name})`} breadcrumbs={softwareBreadcrumbs(query.data, t('pages.software'))} menu={query.data.canChange ? (
                <PopoverMenu label={t('actions.menu')}>
                    <PopoverMenuItem href={softwareEditPath(id)}>{t('actions.edit')}</PopoverMenuItem>
                </PopoverMenu>
            ) : undefined}>
            <Stack gap="xl">
                <Details software={query.data}/>
                <SoftwareRatingProvider id={id}><SoftwareRating/></SoftwareRatingProvider>
                <Galleries id={id} title={query.data.title} canChange={query.data.canChange}/>
                <Manuals id={id}/>
                <ReleasesAndResults id={id} canChange={query.data.canChange}/>
                <CompilationPrograms id={id} programs={query.data.compilationItems}/>
                <Votes id={id}/>
                <AdditionNote addition={query.data.added}/>
                <Comments target={{type: 'software', id}}/>
                <History entry={{type: 'software', id}}/>
            </Stack>
        </PageLayout>
    );
}

function Details({software}: {readonly software: SoftwareDetails}) {
    const {t} = useTranslation();
    const lines = linesOf(software.description);
    const instructions = linesOf(software.instructions);
    return (
        <Stack gap="lg">
            <Section label={t('fields.platform')}><Text>{software.platform.name}</Text></Section>
            {software.releaseDate !== null && (
                <Section label={t('fields.releaseDate')}>
                    <Text>
                        <TextLink href={catalogHrefOf({year: releaseYear(software.releaseDate)})}>
                            {releaseDateText(software.releaseDate)}
                        </TextLink>
                    </Text>
                </Section>
            )}
            {software.preservation !== 'unknown' && (
                <Section label={t('fields.preservation')}><Text>{t(`software.preservation.${software.preservation}`)}</Text></Section>
            )}
            <Lineage lineage={software.lineage}/>
            {software.hardware.length > 0 && (
                <Stack as="section" gap="xs" ariaLabel={t('fields.hardware')}>
                    <Text variant="label" tone="muted">{t('fields.hardware')}</Text>
                    <HardwareList hardware={software.hardware}/>
                </Stack>
            )}
            {software.categories.length > 0 && (
                <Stack as="section" gap="xs" ariaLabel={t('fields.categories')}>
                    <Text variant="label" tone="muted">{t('fields.categories')}</Text>
                    <Stack as="ul" gap="xs">
                        {software.categories.map((category) => <li key={category.id}><Branch category={category}/></li>)}
                    </Stack>
                </Stack>
            )}
            <ProgramCredits credits={software.credits}/>
            <RelatedPrograms label={t('software.includedInCompilations')} programs={software.compilations}/>
            <ProgramLinks sources={software.sources} links={software.links}/>
            {lines.length > 0 && (
                <Stack gap="sm">
                    {lines.map((line, index) => <Text key={index}>{line}</Text>)}
                </Stack>
            )}
            {instructions.length > 0 && (
                <Stack as="section" gap="sm" ariaLabel={t('fields.instructions')}>
                    <Text variant="label" tone="muted">{t('fields.instructions')}</Text>
                    {instructions.map((line, index) => <Text key={index}>{line}</Text>)}
                </Stack>
            )}
        </Stack>
    );
}

/** Where the work comes from: the kind with its reliability and rework, then the original; unknown parts left out. */
function Lineage({lineage}: {readonly lineage: SoftwareLineage}) {
    const {t} = useTranslation();
    const {kind, reliability, rework, source} = lineage;
    let summary: string | null = null;
    if (kind !== null) {
        const reliable = reliability === null ? '' : ` (${t(`software.lineage.reliabilityNotes.${reliability}`)})`;
        const reworked = rework.length === 0 ? '' : `; ${rework.map((code) => t(`software.lineage.reworkNotes.${code}`)).join(', ')}`;
        summary = `${t(`software.lineage.kinds.${kind}`)}${reliable}${reworked}`;
    }
    return (
        <>
            {summary !== null && <Section label={t('fields.lineage')}><Text>{summary}</Text></Section>}
            {source !== null && <Section label={t('fields.lineageSource')}><Text><TextWithLinks text={source}/></Text></Section>}
        </>
    );
}

const WEB_ADDRESS = /(https?:\/\/\S+)/;

/** A text with every web address in it leading to its page. */
function TextWithLinks({text}: {readonly text: string}) {
    return text.split(WEB_ADDRESS).map((part, index) => (
        // The parts of a text keep their places: the index is their identity.
        index % 2 === 1 ? <TextLink key={index} href={part}>{part}</TextLink> : <Fragment key={index}>{part}</Fragment>
    ));
}

function ProgramLinks({sources, links}: Pick<SoftwareDetails, 'sources' | 'links'>) {
    const {t} = useTranslation();
    const addresses = new Map(sources.map(({url, archive}) => [url, archive]));
    for (const {url} of links) {
        if (addresses.has(url)) {
            continue;
        }
        const hostname = webHostname(url);
        if (hostname !== null) {
            addresses.set(url, hostname);
        }
    }
    if (addresses.size === 0) {
        return null;
    }
    const label = t('software.links');
    return (
        <Stack as="section" gap="xs" ariaLabel={label}>
            <Text variant="label" tone="muted">{label}</Text>
            <Stack as="ul" gap="xs">
                {Array.from(addresses, ([url, title]) => <li key={url}><TextLink href={url}>{title}</TextLink></li>)}
            </Stack>
        </Stack>
    );
}

function webHostname(url: string): string | null {
    try {
        const address = new URL(url);
        return address.protocol === 'http:' || address.protocol === 'https:'
            ? address.hostname.replace(/^www\./u, '')
            : null;
    } catch {
        return null;
    }
}

function ProgramCredits({credits}: {readonly credits: readonly SoftwareCredit[]}) {
    const {t} = useTranslation();
    const developers = credits.filter((credit) => credit.roles.includes('developer'));
    const publishers = credits.filter((credit) => credit.roles.includes('publisher'));
    const authors = credits.filter((credit) => !credit.roles.includes('developer') && !credit.roles.includes('publisher'));
    return (
        <>
            <CreditField label={t('roles.software.developer')} credits={developers}/>
            <CreditField label={t('roles.software.publisher')} credits={publishers}/>
            {authors.length > 0 && (
                <Section label={t('fields.credits')}>
                    <SoftwareCreditList credits={authors} creditHref={creditHref}/>
                </Section>
            )}
        </>
    );
}

function CreditField({label, credits}: {readonly label: string; readonly credits: readonly SoftwareCredit[]}) {
    if (credits.length === 0) {
        return null;
    }
    return (
        <Stack as="section" gap="xs" ariaLabel={label}>
            <Text variant="label" tone="muted">{label}</Text>
            <SoftwareCreditList credits={credits} creditHref={creditHref} namesOnly/>
        </Stack>
    );
}

function RelatedPrograms({label, programs = []}: {readonly label: string; readonly programs: readonly SoftwareProgram[] | undefined}) {
    if (programs.length === 0) {
        return null;
    }
    return (
        <Stack as="section" gap="xs" ariaLabel={label}>
            <Text variant="label" tone="muted">{label}</Text>
            <Stack as="ul" gap="xs">
                {programs.map((program) => (
                    <li key={program.id}><TextLink href={softwarePath(program.id)}>{program.title}</TextLink></li>
                ))}
            </Stack>
        </Stack>
    );
}

/** Who voted on the software, asked for once the block comes into view. */
function Votes({id}: SoftwareViewProps) {
    const [ref, visible] = useInViewport();
    return <SoftwareVotesProvider id={id} enabled={visible}><SoftwareVotes viewportRef={ref}/></SoftwareVotesProvider>;
}

/** The lines of a text that hold something; none of none. */
function linesOf(text: string | null | undefined): readonly string[] {
    return text?.split('\n').filter((line) => line.trim() !== '') ?? [];
}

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

/** A category of the software with its branch from the top of the tree down to it, each step leading to its catalog. */
function Branch({category}: {readonly category: SoftwareCategory}) {
    return (
        <Inline as="ul" gap="xs" align="center" wrap ariaLabel={category.branch.map((step) => step.title).join(' › ')}>
            {category.branch.map((step, index) => (
                <Fragment key={step.id}>
                    {index > 0 && <li aria-hidden="true"><Text as="span" tone="muted">›</Text></li>}
                    <li><Chip href={catalogHrefOf({category: step.id})}>{step.title}</Chip></li>
                </Fragment>
            ))}
        </Inline>
    );
}

function Section({label, children}: {readonly label: string; readonly children: ReactNode}) {
    return (
        <Stack gap="xs">
            <Text variant="label" tone="muted">{label}</Text>
            {children}
        </Stack>
    );
}

/** Tells when the block it is attached to comes into view. */
type ViewportRef = ReturnType<typeof useInViewport>[0];

/** The galleries of the software, the screenshots first (docs/domain/software.md#pictures). */
const GALLERIES: readonly Gallery[] = ['screenshots', 'maps', 'covers', 'adverts'];

/**
 * The pictures come below the details: they are asked for once the place of the screenshots comes into view
 * (docs/data-loading.md), every gallery together, as the others usually have none and hold no place of their own.
 */
function Galleries({id, title, canChange}: SoftwareViewProps & {readonly title: string; readonly canChange: boolean}) {
    const [ref, visible] = useInViewport();
    return GALLERIES.map((gallery) => <Pictures key={gallery} id={id} title={title} canChange={canChange} gallery={gallery} enabled={visible} viewportRef={ref}/>);
}

interface PicturesProps extends SoftwareViewProps {
    readonly title: string;
    readonly canChange: boolean;
    readonly gallery: Gallery;
    readonly enabled: boolean;
    readonly viewportRef: ViewportRef;
}

/** The pictures of a gallery; whoever may change the software moves them right on their thumbnails. */
function Pictures({id, title, canChange, gallery, enabled, viewportRef}: PicturesProps) {
    return (
        <ScreenshotsProvider softwareId={id} gallery={gallery} enabled={enabled}>
            {canChange ? (
                <EditScreenshotsProvider softwareId={id} gallery={gallery} enabled={enabled}>
                    <SoftwareScreenshots title={title} gallery={gallery} viewportRef={viewportRef} controls={(index) => <MoveScreenshotButtons index={index}/>} note={<ScreenshotsChangeError/>}/>
                </EditScreenshotsProvider>
            ) : <SoftwareScreenshots title={title} gallery={gallery} viewportRef={viewportRef}/>}
        </ScreenshotsProvider>
    );
}

/** The manuals of the software after its pictures: asked for once they come into view, holding no place till then. */
function Manuals({id}: SoftwareViewProps) {
    const [ref, visible] = useInViewport();
    return (
        <div ref={ref}>
            <ManualsProvider softwareId={id} enabled={visible}><SoftwareManuals/></ManualsProvider>
        </div>
    );
}

/**
 * The releases are lower on the page: they are asked for once the block comes into view (docs/data-loading.md), and
 * with them the compos the software entered, which usually are none and hold no place of their own.
 */
function ReleasesAndResults({id, canChange}: SoftwareViewProps & {readonly canChange: boolean}) {
    const [ref, visible] = useInViewport();
    return (
        <>
            <SoftwareReleasesProvider id={id} enabled={visible}><Releases id={id} canChange={canChange} viewportRef={ref}/></SoftwareReleasesProvider>
            <SoftwareCompoEntriesProvider software={id} enabled={visible}><SoftwareCompoResults/></SoftwareCompoEntriesProvider>
        </>
    );
}

/** A screenshot taken while a release is played here goes to the screenshots of the software. */
function Releases({id, canChange, viewportRef}: SoftwareViewProps & {readonly canChange: boolean; readonly viewportRef: ViewportRef}) {
    const {t} = useTranslation();
    const addsEntries = useAbility('add-entries');
    const query = useSoftwareReleases();
    const skeleton = useSkeleton(query);
    const headingId = useId();
    if (skeleton || query.isPending) {
        return <section ref={viewportRef} aria-label={t('release.releases')}><ReleasesBlockSkeleton/></section>;
    }
    return (
        <section aria-labelledby={headingId}>
            <Stack gap="md">
                <Inline gap="sm" justify="between" wrap>
                    <Heading level={2} variant="title" id={headingId}>{t('release.releases')}</Heading>
                    {addsEntries && <Button href={releaseNewPath(id)} color="secondary">{t('actions.addRelease')}</Button>}
                </Inline>
                <SoftwareReleases softwareId={id} creditHref={creditHref} play={(release) => <PlayReleaseButton softwareId={id} release={release} screenshotsOf={canChange ? 'software' : undefined}/>} actions={(release) => release.canChange && (
                    <Button href={releaseEditPath(id, release.id)} color="secondary" ariaLabel={t('release.editNamed', {title: release.title})}>{t('actions.edit')}</Button>
                )}/>
            </Stack>
        </section>
    );
}

type CompilationProgramsProps = SoftwareViewProps & {readonly programs: readonly SoftwareProgram[]};

function CompilationPrograms({id, programs}: CompilationProgramsProps) {
    const [ref, visible] = useInViewport();
    if (programs.length === 0) {
        return null;
    }
    return (
        <CompilationProgramsProvider id={id} enabled={visible}>
            <CompilationCards viewportRef={ref} programs={programs}/>
        </CompilationProgramsProvider>
    );
}

function CompilationCards({viewportRef, programs}: {readonly viewportRef: Ref<HTMLElement>; readonly programs: readonly SoftwareProgram[]}) {
    const {t} = useTranslation();
    const headingId = useId();
    const query = useCompilationPrograms();
    const pending = useSkeleton(query) || query.isPending;
    if (query.isLoadingError || (!pending && query.data.length === 0)) {
        return null;
    }
    return (
        <section ref={viewportRef} {...(pending ? {'aria-label': t('fields.compilationItems')} : {'aria-labelledby': headingId})}>
            <Stack gap="md">
                {pending
                    ? <TextSkeleton variant="title"/>
                    : <Heading level={2} variant="title" id={headingId}>{t('fields.compilationItems')}</Heading>}
                {pending ? (
                    <CardGrid>
                        {programs.map(({id}) => <li key={id}><SoftwareCardSkeleton/></li>)}
                    </CardGrid>
                ) : (
                    <LoadingState loading={query.isRefetching}>
                        <CardGrid>
                            {query.data.map((program) => (
                                <li key={program.id}>
                                    <SoftwareCard software={program} href={softwarePath(program.id)}/>
                                </li>
                            ))}
                        </CardGrid>
                    </LoadingState>
                )}
            </Stack>
        </section>
    );
}

/** The discussion of the software, asked for once the block comes into view. */
function Comments({target}: {readonly target: CommentTarget}) {
    const [ref, visible] = useInViewport();
    return <CommentThreadProvider target={target} enabled={visible}><CommentThread viewportRef={ref}/></CommentThreadProvider>;
}

/** Who touched the entry, when and how, asked for once the block comes into view. */
function History({entry}: {readonly entry: JournaledEntry}) {
    const [ref, visible] = useInViewport();
    return <EntryHistoryProvider entry={entry} enabled={visible}><EntryHistory viewportRef={ref}/></EntryHistoryProvider>;
}
