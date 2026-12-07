import type {components} from '@/shared/api';
import type {Picture} from '@/shared/ui/screenshot-gallery';

type ScreenshotFormat = components['schemas']['ScreenshotFormat'];

/** The screen of a monitor, which every video mode of a machine fills whatever its resolution. */
const MONITOR = 4 / 3;

/**
 * The aspect each native screenshot is shown in, by its format (docs/formats); none for a picture, shown as it is. A
 * native screenshot is drawn in the resolution of its mode, so how wide its points are is told here.
 */
const ASPECTS: Readonly<Record<ScreenshotFormat, number | undefined>> = {
    png: undefined,
    jpeg: undefined,
    gif: undefined,
    webp: undefined,
    bmp: undefined,
    v6c: MONITOR,
    v6h: MONITOR,
    bkm: MONITOR,
    bkc: MONITOR,
    bk11: MONITOR,
    a7l: MONITOR,
    a7m: MONITOR,
    a7h: MONITOR,
    a7t: MONITOR,
    a7w: MONITOR,
    a9c: MONITOR,
    a9m: MONITOR,
    a9h: MONITOR,
    a9d: MONITOR,
    a9t: MONITOR,
    a9w: MONITOR,
    a2t: MONITOR,
    a2h: MONITOR,
    a2x: MONITOR,
};

/** The pictures of screenshots, each shown as its format asks. */
export function screenshotPictures(screenshots: readonly {readonly url: string; readonly format: ScreenshotFormat}[]): Picture[] {
    return screenshots.map((screenshot) => ({url: screenshot.url, aspectRatio: ASPECTS[screenshot.format]}));
}
