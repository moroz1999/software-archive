import {type ReactNode, useState} from 'react';
import {useMutation, useQuery, useQueryClient} from '@tanstack/react-query';
import {useTranslation} from 'react-i18next';
import {deleteManual, type ManualFileProblem, manualFileProblem, manualsQuery, movedInOrder, reorderManuals, uploadManuals} from '@/entities/software';
import {type BusinessError, businessErrorMessage, businessErrorOf} from '@/shared/api';
import {manualsMessages} from '../config/messages';
import {EditManualsContext, type EditManualsState} from './edit-manuals-context';

export interface EditManualsProviderProps {
    readonly softwareId: string;
    /** The block has come into view: only then are the manuals asked for (docs/data-loading.md). */
    readonly enabled: boolean;
    readonly children: ReactNode;
}

/** Adding, deleting and reordering the manuals of software. */
export function EditManualsProvider({softwareId, enabled, children}: EditManualsProviderProps) {
    const {t} = useTranslation();
    const queryClient = useQueryClient();
    const manuals = manualsQuery(softwareId);
    const query = useQuery({...manuals, enabled});
    // Why the files chosen last cannot be manuals, found before anything is sent.
    const [problem, setProblem] = useState<ManualFileProblem | null>(null);

    const refresh = async () => {
        await queryClient.invalidateQueries({queryKey: manuals.queryKey, exact: true});
    };
    const upload = useMutation({
        mutationFn: (files: readonly File[]) => uploadManuals(softwareId, files),
        onSuccess: refresh,
    });
    const reorder = useMutation({
        mutationFn: (order: readonly string[]) => reorderManuals(softwareId, order),
        onSuccess: refresh,
        onError: async (error) => {
            // Changed meanwhile: shown as they are now, to be moved again.
            if (businessErrorOf(error)?.status === 409) {
                await refresh();
            }
        },
    });
    const remove = useMutation({
        mutationFn: (id: string) => deleteManual(softwareId, id),
        onSuccess: refresh,
    });

    // One change at a time: a new one forgets how the last went.
    const start = () => {
        setProblem(null);
        upload.reset();
        reorder.reset();
        remove.reset();
    };
    const message = (error: BusinessError | undefined) => error === undefined ? undefined : businessErrorMessage(error, manualsMessages(t));

    const state: EditManualsState = {
        query,
        upload: (files) => {
            start();
            const found = files.map(manualFileProblem).find((one) => one !== null) ?? null;
            if (found === null) {
                upload.mutate(files);
            } else {
                setProblem(found);
            }
        },
        move: (id, by) => {
            const ids = query.data?.map((manual) => manual.id) ?? [];
            const order = movedInOrder(ids, id, by);
            if (order !== ids) {
                start();
                reorder.mutate(order);
            }
        },
        remove: (id) => {
            start();
            remove.mutate(id);
        },
        busy: upload.isPending || reorder.isPending || remove.isPending,
        error: problem === null ? message(businessErrorOf(upload.error) ?? businessErrorOf(reorder.error)) : t(`manuals.errors.${problem}`),
        deleteError: message(businessErrorOf(remove.error)),
        deleted: remove.isSuccess ? remove.variables : undefined,
    };
    return <EditManualsContext value={state}>{children}</EditManualsContext>;
}
