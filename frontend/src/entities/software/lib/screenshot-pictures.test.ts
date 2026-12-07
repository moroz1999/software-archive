import {describe, expect, it} from 'vitest';
import {screenshotPictures} from './screenshot-pictures';

describe(screenshotPictures, () => {
    it('shows the screen of every video mode of a machine stretched to the screen of its monitor, 4:3', () => {
        expect(screenshotPictures([
            {url: '/api/screenshots/v6c/1', format: 'v6c'},
            {url: '/api/screenshots/bkm/2', format: 'bkm'},
            {url: '/api/screenshots/a7l/3', format: 'a7l'},
            {url: '/api/screenshots/a2x/4', format: 'a2x'},
        ])).toStrictEqual([
            {url: '/api/screenshots/v6c/1', aspectRatio: 4 / 3},
            {url: '/api/screenshots/bkm/2', aspectRatio: 4 / 3},
            {url: '/api/screenshots/a7l/3', aspectRatio: 4 / 3},
            {url: '/api/screenshots/a2x/4', aspectRatio: 4 / 3},
        ]);
    });

    it('shows a picture as it is', () => {
        expect(screenshotPictures([{url: '/api/screenshots/png/1', format: 'png'}]))
            .toStrictEqual([{url: '/api/screenshots/png/1', aspectRatio: undefined}]);
    });
});
