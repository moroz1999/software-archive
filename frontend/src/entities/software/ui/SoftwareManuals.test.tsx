import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, within} from '@testing-library/react';
import {type components, subscribeSystemErrors, type SystemErrorReport} from '@/shared/api';
import {json, renderWithQueries, stubFetch} from '@/shared/lib/test';
import {ManualsProvider} from '../model/ManualsProvider';
import {SoftwareManuals} from './SoftwareManuals';

const ID = '00000000-0000-0000-0001-000000000001';

function manual(n: number, fileName: string, format: components['schemas']['ManualFormat'], size: number) {
    const id = `00000000-0000-0000-0077-00000000000${String(n)}`;
    return {id, fileName, format, size, url: `/api/manuals/${id}`} satisfies components['schemas']['ManualDto'];
}

const GUIDE = manual(1, 'Elite — руководство.pdf', 'pdf', 2 * 1024 * 1024);
const README = manual(2, 'readme.txt', 'txt', 800);
const SCANS = manual(3, 'Elite scans.djvu', 'djvu', 5 * 1024 * 1024);
const WORD = manual(4, 'Elite.docx', 'docx', 30 * 1024);

function renderManuals({enabled = true}: {readonly enabled?: boolean} = {}) {
    renderWithQueries(
        <ManualsProvider softwareId={ID} enabled={enabled}>
            <SoftwareManuals/>
        </ManualsProvider>,
    );
}

describe(SoftwareManuals, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('lists the manuals in their order under their original names, with their format and size', async () => {
        const fetchMock = stubFetch(json([GUIDE, README, SCANS]));
        renderManuals();

        const section = await screen.findByRole('region', {name: 'Manuals and instructions'});
        const links = within(section).getAllByRole('link');

        expect(links.map((link) => link.textContent)).toStrictEqual(['Elite — руководство.pdf', 'readme.txt', 'Elite scans.djvu']);
        expect(within(section).getByText('PDF, 2 MB')).toBeInTheDocument();
        expect(within(section).getByText('TXT, 800 B')).toBeInTheDocument();
        expect(within(section).getByText('DJVU, 5 MB')).toBeInTheDocument();
        expect(fetchMock.mock.calls[0]?.[0]).toBe(`/api/software/${ID}/manuals`);
    });

    it('opens a PDF and a text in a new tab', async () => {
        stubFetch(json([GUIDE, README, SCANS, WORD]));
        renderManuals();

        const guide = await screen.findByRole('link', {name: GUIDE.fileName});

        expect(guide).toHaveAttribute('href', GUIDE.url);
        expect(guide).toHaveAttribute('target', '_blank');
        expect(screen.getByRole('link', {name: README.fileName})).toHaveAttribute('target', '_blank');
    });

    it('downloads any other manual', async () => {
        stubFetch(json([GUIDE, README, SCANS, WORD]));
        renderManuals();

        const scans = await screen.findByRole('link', {name: SCANS.fileName});

        expect(scans).toHaveAttribute('href', SCANS.url);
        expect(scans).not.toHaveAttribute('target', '_blank');
        expect(screen.getByRole('link', {name: WORD.fileName})).not.toHaveAttribute('target', '_blank');
    });

    it('shows nothing when there are none', async () => {
        const fetchMock = stubFetch(json([]));
        renderManuals();

        await vi.waitFor(() => {
            expect(fetchMock).toHaveBeenCalledTimes(1);
        });

        expect(screen.queryByRole('region', {name: 'Manuals and instructions'})).not.toBeInTheDocument();
    });

    it('asks for nothing until in view', () => {
        const fetchMock = stubFetch(json([GUIDE]));
        renderManuals({enabled: false});

        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('hands a system error to the error dialog', async () => {
        stubFetch(json({status: 500}, 500));
        const reports: SystemErrorReport[] = [];
        const unsubscribe = subscribeSystemErrors((report) => reports.push(report));
        renderManuals();

        await vi.waitFor(() => {
            expect(reports).toHaveLength(1);
        });

        expect(screen.queryByRole('region', {name: 'Manuals and instructions'})).not.toBeInTheDocument();

        unsubscribe();
    });
});
