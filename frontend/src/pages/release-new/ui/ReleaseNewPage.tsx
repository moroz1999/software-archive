import {useNavigate, useParams} from 'react-router';
import {releasePath, requireSoftwareId} from '@/entities/software';
import {ReleaseCreator} from '@/widgets/release-editor';

export function ReleaseNewPage() {
    const id = requireSoftwareId(useParams()['id']);
    const navigate = useNavigate();
    return (
        <ReleaseCreator softwareId={id} onCreated={(releaseId) => {
            void navigate(releasePath(id, releaseId));
        }}/>
    );
}
