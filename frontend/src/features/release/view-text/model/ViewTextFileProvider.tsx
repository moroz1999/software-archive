import {type ReactNode, useState} from 'react';
import {useQuery} from '@tanstack/react-query';
import {releaseTextFileQuery} from '../api/text-file-queries';
import {ViewTextFileContext, type ViewTextFileState} from './view-text-file-context';

export interface ViewTextFileProviderProps {
    readonly softwareId: string;
    readonly releaseId: string;
    readonly fileId: string;
    readonly children: ReactNode;
}

/** Opening a text file of a release: its text is read only when it is opened. */
export function ViewTextFileProvider({softwareId, releaseId, fileId, children}: ViewTextFileProviderProps) {
    const [open, setOpen] = useState(false);
    const text = useQuery({...releaseTextFileQuery(softwareId, releaseId, fileId), enabled: open});
    const state: ViewTextFileState = {
        open,
        show: () => {
            setOpen(true);
        },
        close: () => {
            setOpen(false);
        },
        text,
    };
    return <ViewTextFileContext value={state}>{children}</ViewTextFileContext>;
}
