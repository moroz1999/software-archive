import {useInViewport} from '@/shared/lib/screen';
import {EditManualsProvider} from '../model/EditManualsProvider';
import {ManualsEditor} from './ManualsEditor';

export interface ManualsEditorSectionProps {
    readonly softwareId: string;
}

/** The manuals to change, below a form: asked for once they come into view (docs/data-loading.md). */
export function ManualsEditorSection({softwareId}: ManualsEditorSectionProps) {
    const [ref, visible] = useInViewport();
    return (
        <div ref={ref}>
            <EditManualsProvider softwareId={softwareId} enabled={visible}>
                <ManualsEditor/>
            </EditManualsProvider>
        </div>
    );
}
