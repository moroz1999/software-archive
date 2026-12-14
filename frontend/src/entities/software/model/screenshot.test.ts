import {describe, expect, it} from 'vitest';
import {SCREENSHOT_MAX_BYTES, screenshotFileProblem} from './screenshot';

function file(type: string, size = 3): File {
    return new File([new Uint8Array(size)], 'shot', {type});
}

describe(screenshotFileProblem, () => {
    it('takes PNG, JPEG, GIF, WebP and BMP pictures', () => {
        for (const type of ['image/png', 'image/jpeg', 'image/gif', 'image/webp', 'image/bmp']) {
            expect(screenshotFileProblem(file(type))).toBeNull();
        }
    });

    it('refuses any other kind of file', () => {
        expect(screenshotFileProblem(file('image/tiff'))).toBe('format');
        expect(screenshotFileProblem(file('text/plain'))).toBe('format');
        expect(screenshotFileProblem(file(''))).toBe('format');
    });

    it('takes a picture of 10 MB and no more', () => {
        expect(screenshotFileProblem(file('image/png', SCREENSHOT_MAX_BYTES))).toBeNull();
        expect(screenshotFileProblem(file('image/png', SCREENSHOT_MAX_BYTES + 1))).toBe('size');
    });
});
