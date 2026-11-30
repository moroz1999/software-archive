import {useNavigate, useParams, useSearchParams} from 'react-router';
import {compoPath, eventPath, requireCompoId, requireEventId} from '@/entities/events';
import {parsePageParam} from '@/shared/lib/page-param';
import {CompoEditor} from '@/widgets/event-editor';

export function CompoEditPage() {
    const params = useParams();
    const [search] = useSearchParams();
    const event = requireEventId(params['id']);
    const compo = requireCompoId(params['compoId']);
    const navigate = useNavigate();
    return (
        <CompoEditor
            event={event}
            compo={compo}
            page={parsePageParam(search.get('page'))}
            onSaved={() => {
                void navigate(compoPath(event, compo));
            }}
            onDeleted={() => {
                void navigate(eventPath(event));
            }}
        />
    );
}
