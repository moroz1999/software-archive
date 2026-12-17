import {describe, expect, it, vi} from 'vitest';
import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableIndent, TableRow} from './Table';

describe(Table, () => {
    it('is a table of named columns and rows', () => {
        render(
            <Table label="Releases">
                <TableHead>
                    <TableRow><TableHeaderCell>Title</TableHeaderCell><TableHeaderCell align="center">Year</TableHeaderCell></TableRow>
                </TableHead>
                <TableBody>
                    <TableRow><TableCell>Elite</TableCell><TableCell align="center">1985</TableCell></TableRow>
                </TableBody>
            </Table>,
        );

        expect(screen.getByRole('table', {name: 'Releases'})).toBeInTheDocument();
        expect(screen.getAllByRole('columnheader').map((header) => header.textContent)).toStrictEqual(['Title', 'Year']);
        expect(screen.getAllByRole('cell').map((cell) => cell.textContent)).toStrictEqual(['Elite', '1985']);
    });

    it('sorts by a column through its header', async () => {
        const onSort = vi.fn<() => void>();
        render(
            <Table label="Releases">
                <TableHead><TableRow><TableHeaderCell sort="ascending" onSort={onSort}>Title</TableHeaderCell></TableRow></TableHead>
            </Table>,
        );

        await userEvent.click(screen.getByRole('button', {name: 'Title'}));

        expect(onSort).toHaveBeenCalledExactlyOnceWith();
        expect(screen.getByRole('columnheader', {name: 'Title'})).toHaveAttribute('aria-sort', 'ascending');
    });

    it('highlights only the rows marked with a warning', () => {
        render(
            <Table label="Releases">
                <TableBody>
                    <TableRow tone="warning"><TableCell>Missing a translation</TableCell></TableRow>
                    <TableRow><TableCell>Complete</TableCell></TableRow>
                </TableBody>
            </Table>,
        );

        expect(screen.getByRole('row', {name: 'Missing a translation'})).toHaveClass('warning');
        expect(screen.getByRole('row', {name: 'Complete'})).not.toHaveClass('warning');
    });

    it('tells a sortable column not sorted now', () => {
        render(
            <Table label="Releases">
                <TableHead><TableRow><TableHeaderCell sort="none" onSort={vi.fn<() => void>()}>Year</TableHeaderCell></TableRow></TableHead>
            </Table>,
        );

        expect(screen.getByRole('columnheader', {name: 'Year'})).toHaveAttribute('aria-sort', 'none');
    });

    it('has no sort button on a column that does not sort', () => {
        render(
            <Table label="Releases">
                <TableHead><TableRow><TableHeaderCell>Version</TableHeaderCell></TableRow></TableHead>
            </Table>,
        );

        expect(screen.queryByRole('button')).not.toBeInTheDocument();
        expect(screen.getByRole('columnheader', {name: 'Version'})).not.toHaveAttribute('aria-sort');
    });

    it('marks how deep a row of a tree lies with a rule per level, unseen by assistive technology', () => {
        const {container} = render(<TableIndent depth={2}/>);

        const indent = container.firstElementChild;

        expect(indent).toHaveAttribute('aria-hidden', 'true');
        expect(indent?.children).toHaveLength(2);
    });

    it('adds nothing before a row at the top of a tree', () => {
        const {container} = render(<TableIndent depth={0}/>);

        expect(container).toBeEmptyDOMElement();
    });
});
