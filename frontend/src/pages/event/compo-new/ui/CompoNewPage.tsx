import {useNavigate, useParams} from 'react-router';
import {compoPath, requireEventId} from '@/entities/events';
import {CompoCreator} from '@/widgets/event-editor';

export function CompoNewPage() {
    const event = requireEventId(useParams()['id']);
    const navigate = useNavigate();
    return (
        <CompoCreator event={event} onCreated={(id) => {
            void navigate(compoPath(event, id));
        }}/>
    );
}
