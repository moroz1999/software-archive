import {authorPath} from '@/entities/authors';
import {categoryEditPath} from '@/entities/categories';
import {eventPath} from '@/entities/events';
import {groupPath} from '@/entities/groups';
import {labelPath} from '@/entities/labels';
import {releasePath, softwarePath} from '@/entities/software';
import type {components} from '@/shared/api';

type JournaledEntry = components['schemas']['JournalEntryDto.EntryDto'];

/**
 * The page of an entry named by an action; none once it is deleted. A release is reached through its software,
 * which every action on a release names as the entry it went to.
 */
export function entryHref(entry: JournaledEntry, other: JournaledEntry | null): string | null {
    if (entry.title === null) {
        return null;
    }
    switch (entry.type) {
        case 'software': return softwarePath(entry.id);
        case 'release': return other?.type === 'software' ? releasePath(other.id, entry.id) : null;
        case 'person': return authorPath(entry.id);
        case 'group': return groupPath(entry.id);
        case 'label': return labelPath(entry.id);
        case 'category': return categoryEditPath(entry.id);
        case 'event': return eventPath(entry.id);
    }
}
