import type {ReactNode} from 'react';
import {TextSkeleton} from '../skeleton';
import {Table, TableBody, TableCell, TableHead, TableHeaderCell, TableRow} from './Table';

export interface TableSkeletonProps {
    /** The name of the table it stands for. */
    readonly label: string;
    readonly columns: number;
    readonly rows: number;
    /** A last column without a name: what can be done with a row, such as the bone of a button. */
    readonly action?: ReactNode;
}

function upTo(count: number): readonly number[] {
    return Array.from({length: count}, (_, index) => index);
}

/** A table while it loads: bones for the names of its columns and for its cells, in rows as high as those of text. */
export function TableSkeleton({label, columns, rows, action}: TableSkeletonProps) {
    return (
        <Table label={label}>
            <TableHead>
                <TableRow>
                    {upTo(columns).map((column) => <TableHeaderCell key={column}><TextSkeleton variant="inherit" width="sm"/></TableHeaderCell>)}
                    {action !== undefined && <TableHeaderCell/>}
                </TableRow>
            </TableHead>
            <TableBody>
                {upTo(rows).map((row) => (
                    <TableRow key={row}>
                        {upTo(columns).map((column) => <TableCell key={column}><TextSkeleton variant="inherit" width="sm"/></TableCell>)}
                        {action !== undefined && <TableCell align="end">{action}</TableCell>}
                    </TableRow>
                ))}
            </TableBody>
        </Table>
    );
}
