import {useParams} from 'react-router';
import {requireEventId} from '@/entities/events';
import {EventView} from '@/widgets/event-view';

export function EventViewPage() {
    const id = requireEventId(useParams()['id']);
    return <EventView id={id}/>;
}
