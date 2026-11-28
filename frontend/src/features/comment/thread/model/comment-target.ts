import type {CommentTargetType} from '@/entities/comments';

/** The entry a discussion is about. */
export interface CommentTarget {
    readonly type: CommentTargetType;
    readonly id: string;
}
