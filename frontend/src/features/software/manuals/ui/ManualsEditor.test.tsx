import {afterEach, describe, expect, it, vi} from 'vitest';
import {screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {type components} from '@/shared/api';
import {json, noContent, renderWithQueries, stubFetch} from '@/shared/lib/test';
import {EditManualsProvider} from '../model/EditManualsProvider';
import {ManualsEditor} from './ManualsEditor';

const ID = '00000000-0000-0000-0001-000000000001';
const OF_SOFTWARE = `/api/software/${ID}/manuals`;

function manual(n: number, fileName: string) {
    const id = `00000000-0000-0000-0077-00000000000${String(n)}`;
    return {id, fileName, format: 'pdf', size: 1000 * n, url: `/api/manuals/${id}`} satisfies components['schemas']['ManualDto'];
}

const A = manual(1, 'guide.pdf');
const B = manual(2, 'maps.pdf');
const C = manual(3, 'tips.pdf');
const PDF = new File(['%PDF'], 'guide.pdf', {type: 'application/pdf'});
const DJVU = new File(['AT&T'], 'scans.djvu', {type: ''});

function renderEditor({enabled = true}: {readonly enabled?: boolean} = {}) {
    renderWithQueries(
        <EditManualsProvider softwareId={ID} enabled={enabled}>
            <ManualsEditor/>
        </EditManualsProvider>,
    );
}

/** The names of the manuals, in the order shown. */
async function shownNames(): Promise<readonly (string | null)[]> {
    const list = await screen.findByRole('list', {name: 'Manuals and instructions'});
    return within(list).getAllByRole('link').map((link) => link.textContent);
}

function methodOf(fetchMock: ReturnType<typeof stubFetch>, call: number): string | undefined {
    return fetchMock.mock.calls[call]?.[1]?.method;
}

describe(ManualsEditor, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('shows the manuals in their order and what may be uploaded', async () => {
        stubFetch(json([A, B, C]));
        renderEditor();

        await expect(shownNames()).resolves.toStrictEqual(['guide.pdf', 'maps.pdf', 'tips.pdf']);
        expect(screen.getByText('TXT, PDF, DOC, DOCX, RTF, DjVu, ZIP, RAR or 7z, up to 100 MB each.')).toBeInTheDocument();
    });

    it('moves no manual past an end', async () => {
        stubFetch(json([A, B, C]));
        renderEditor();
        await shownNames();

        expect(screen.getByRole('button', {name: 'Move manual 1 up'})).toBeDisabled();
        expect(screen.getByRole('button', {name: 'Move manual 1 down'})).toBeEnabled();
        expect(screen.getByRole('button', {name: 'Move manual 3 down'})).toBeDisabled();
        expect(screen.getByRole('button', {name: 'Delete manual 2'})).toBeEnabled();
    });

    it('says so when there are none, offering to add some', async () => {
        stubFetch(json([]));
        renderEditor();

        await expect(screen.findByText('No manuals yet.')).resolves.toBeInTheDocument();
        expect(screen.getByRole('button', {name: 'Add manuals'})).toBeEnabled();
    });

    it('asks for nothing until in view', () => {
        const fetchMock = stubFetch(json([A]));
        renderEditor({enabled: false});

        expect(fetchMock).not.toHaveBeenCalled();
    });

    it('uploads the chosen files and shows the manuals anew', async () => {
        const fetchMock = stubFetch(json([A]), json([B, C], 201), json([A, B, C]));
        renderEditor();
        await shownNames();

        await userEvent.upload(screen.getByLabelText('Add manuals'), [PDF, DJVU]);

        await vi.waitFor(async () => {
            await expect(shownNames()).resolves.toStrictEqual(['guide.pdf', 'maps.pdf', 'tips.pdf']);
        });

        expect(fetchMock.mock.calls[1]?.[0]).toBe(OF_SOFTWARE);
        expect(methodOf(fetchMock, 1)).toBe('POST');

        const body = fetchMock.mock.calls[1]?.[1]?.body;

        expect(body instanceof FormData ? body.getAll('files') : null).toStrictEqual([PDF, DJVU]);
    });

    it('refuses a file over 100 MB before sending anything', async () => {
        const fetchMock = stubFetch(json([A]));
        renderEditor();
        await shownNames();

        await userEvent.upload(screen.getByLabelText('Add manuals'), new File([new Uint8Array(100 * 1024 * 1024 + 1)], 'huge.pdf', {type: 'application/pdf'}));

        expect(screen.getByText('A manual can be at most 100 MB.')).toBeInTheDocument();
        expect(fetchMock).toHaveBeenCalledTimes(1);
    });

    it('shows a refusal of the archive next to the manuals', async () => {
        stubFetch(
            json([A]),
            json({status: 422, code: 'manual.format-unsupported', errors: [{field: 'files', code: 'manual.format-unsupported'}]}, 422),
        );
        renderEditor();
        await shownNames();

        await userEvent.upload(screen.getByLabelText('Add manuals'), PDF);

        await expect(screen.findByText('Only TXT, PDF, DOC, DOCX, RTF, DjVu, ZIP, RAR and 7z files can be manuals.')).resolves.toBeInTheDocument();
    });

    it('tells a visitor to sign in and someone who may not that they may not', async () => {
        // The refusal of a visitor tries to refresh their session first, which is refused too.
        stubFetch(json([A]), json({status: 401, code: 'auth.required'}, 401), json({status: 401, code: 'auth.required'}, 401), json({status: 403, code: 'access.denied'}, 403));
        renderEditor();
        await shownNames();

        await userEvent.upload(screen.getByLabelText('Add manuals'), PDF);

        await expect(screen.findByText('Sign in to change the archive.')).resolves.toBeInTheDocument();

        await userEvent.upload(screen.getByLabelText('Add manuals'), PDF);

        await expect(screen.findByText('Only whoever added this, or an administrator, may change it.')).resolves.toBeInTheDocument();
    });

    it('moves a manual by sending every manual in the new order', async () => {
        const fetchMock = stubFetch(json([A, B, C]), noContent(), json([B, A, C]));
        renderEditor();
        await shownNames();

        await userEvent.click(screen.getByRole('button', {name: 'Move manual 2 up'}));

        await vi.waitFor(async () => {
            await expect(shownNames()).resolves.toStrictEqual(['maps.pdf', 'guide.pdf', 'tips.pdf']);
        });

        expect(fetchMock.mock.calls[1]?.[0]).toBe(`${OF_SOFTWARE}/order`);
        expect(methodOf(fetchMock, 1)).toBe('PUT');
        expect(fetchMock.mock.calls[1]?.[1]?.body).toBe(JSON.stringify({order: [B.id, A.id, C.id]}));
    });

    it('shows the manuals as they are now when they changed before the move', async () => {
        stubFetch(json([A, B]), json({status: 409, code: 'manual.order-outdated'}, 409), json([A, B, C]));
        renderEditor();
        await shownNames();

        await userEvent.click(screen.getByRole('button', {name: 'Move manual 1 down'}));

        await expect(screen.findByText('The manuals have changed meanwhile; here they are as they are now.')).resolves.toBeInTheDocument();

        await vi.waitFor(async () => {
            await expect(shownNames()).resolves.toStrictEqual(['guide.pdf', 'maps.pdf', 'tips.pdf']);
        });
    });

    it('deletes a manual after asking', async () => {
        const fetchMock = stubFetch(json([A, B]), noContent(), json([B]));
        renderEditor();
        await shownNames();

        await userEvent.click(screen.getByRole('button', {name: 'Delete manual 1'}));
        const dialog = screen.getByRole('alertdialog', {name: 'Delete manual'});

        expect(dialog).toHaveTextContent('Delete guide.pdf from the archive?');

        await userEvent.click(within(dialog).getByRole('button', {name: 'Delete for good'}));

        await vi.waitFor(async () => {
            await expect(shownNames()).resolves.toStrictEqual(['maps.pdf']);
        });

        expect(fetchMock.mock.calls[1]?.[0]).toBe(`${OF_SOFTWARE}/${A.id}`);
        expect(methodOf(fetchMock, 1)).toBe('DELETE');
    });

    it('shows a refused deletion inside its confirmation', async () => {
        stubFetch(json([A]), json({status: 403, code: 'access.denied'}, 403));
        renderEditor();
        await shownNames();

        await userEvent.click(screen.getByRole('button', {name: 'Delete manual 1'}));
        const dialog = screen.getByRole('alertdialog', {name: 'Delete manual'});
        await userEvent.click(within(dialog).getByRole('button', {name: 'Delete for good'}));

        await expect(within(dialog).findByText('Only whoever added this, or an administrator, may change it.')).resolves.toBeInTheDocument();
    });
});
