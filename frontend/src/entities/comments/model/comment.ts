import type {components} from '@/shared/api';

/** A comment of a discussion with its replies, and what the reader may do to it. */
export type Comment = components['schemas']['CommentDto'];

/** The kind of entry a discussion is about. */
export type CommentTargetType = components['schemas']['CommentTargetType'];
