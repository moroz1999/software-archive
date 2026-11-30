import {useNavigate} from 'react-router';
import {eventPath} from '@/entities/events';
import {EventCreator} from '@/widgets/event-editor';

export function EventNewPage() {
    const navigate = useNavigate();
    return (
        <EventCreator onCreated={(id) => {
            void navigate(eventPath(id));
        }}/>
    );
}
