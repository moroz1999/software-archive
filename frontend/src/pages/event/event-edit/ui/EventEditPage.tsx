import {useNavigate, useParams} from 'react-router';
import {eventPath, EVENTS_PATH, requireEventId} from '@/entities/events';
import {EventEditor} from '@/widgets/event-editor';

export function EventEditPage() {
    const id = requireEventId(useParams()['id']);
    const navigate = useNavigate();
    return (
        <EventEditor
            id={id}
            onSaved={() => {
                void navigate(eventPath(id));
            }}
            onDeleted={() => {
                void navigate(EVENTS_PATH);
            }}
        />
    );
}
