import {describe, expect, it} from 'vitest';
import {movedInOrder} from './moved-in-order';

const A = '00000000-0000-0000-0055-000000000001';
const B = '00000000-0000-0000-0055-000000000002';
const C = '00000000-0000-0000-0055-000000000003';

describe(movedInOrder, () => {
    it('moves one a place back or forth', () => {
        expect(movedInOrder([A, B, C], B, -1)).toStrictEqual([B, A, C]);
        expect(movedInOrder([A, B, C], B, 1)).toStrictEqual([A, C, B]);
    });

    it('keeps one at its end where it is', () => {
        expect(movedInOrder([A, B, C], A, -1)).toStrictEqual([A, B, C]);
        expect(movedInOrder([A, B, C], C, 1)).toStrictEqual([A, B, C]);
    });
});
