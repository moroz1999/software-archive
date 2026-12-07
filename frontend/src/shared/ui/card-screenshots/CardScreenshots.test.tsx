import {describe, expect, it} from 'vitest';
import {fireEvent, render, screen} from '@testing-library/react';
import {CardScreenshots} from './CardScreenshots';

const URLS = ['/api/screenshots/png/1', '/api/screenshots/png/2', '/api/screenshots/png/3'];
const PICTURES = URLS.map((url) => ({url}));

/** The strips the pointer goes over, left to right. */
function strips(container: HTMLElement): HTMLElement[] {
    return Array.from(container.querySelectorAll<HTMLElement>('.strip'));
}

/** The strip of the picture at the index. */
function strip(container: HTMLElement, index: number): HTMLElement {
    const found = strips(container)[index];
    if (found === undefined) {
        throw new Error(`No strip ${String(index)}`);
    }
    return found;
}

/** The frame of the pictures. */
function frame(container: HTMLElement): Element {
    const found = container.firstElementChild;
    if (found === null) {
        throw new Error('No frame');
    }
    return found;
}

describe(CardScreenshots, () => {
    it('shows the first picture in a 4:3 frame, lazily, and loads no other until it is pointed at', () => {
        const {container} = render(<CardScreenshots pictures={PICTURES} alt="Elite"/>);

        expect(container.firstElementChild).toHaveClass('frame');
        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/png/1');
        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('loading', 'lazy');
        expect(container.querySelectorAll('img')).toHaveLength(1);
    });

    it('keeps the pictures once shown, so going back to one loads it no more', () => {
        const {container} = render(<CardScreenshots pictures={PICTURES} alt="Elite"/>);
        fireEvent.pointerEnter(strip(container, 2));
        fireEvent.pointerLeave(frame(container));

        const sources = Array.from(container.querySelectorAll('img'), (picture) => picture.getAttribute('src'));

        expect(sources).toStrictEqual(['/api/screenshots/png/1', '/api/screenshots/png/3']);
    });

    it('shows the picture of the strip the pointer is over and the first once it leaves', () => {
        const {container} = render(<CardScreenshots pictures={PICTURES} alt="Elite"/>);
        fireEvent.pointerEnter(strip(container, 2));

        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/png/3');

        fireEvent.pointerEnter(strip(container, 1));

        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/png/2');

        fireEvent.pointerLeave(frame(container));

        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/png/1');
    });

    it('marks the strip of the shown picture', () => {
        const {container} = render(<CardScreenshots pictures={PICTURES} alt="Elite"/>);

        expect(strips(container).map((strip) => strip.classList.contains('active'))).toStrictEqual([true, false, false]);

        fireEvent.pointerEnter(strip(container, 2));

        expect(strips(container).map((strip) => strip.classList.contains('active'))).toStrictEqual([false, false, true]);
    });

    it('has no strips for a single picture', () => {
        const {container} = render(<CardScreenshots pictures={[{url: '/api/screenshots/png/1'}]} alt="Elite"/>);

        expect(strips(container)).toHaveLength(0);
        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/png/1');
    });

    it('shows the first picture again when the pictures change', () => {
        const {container, rerender} = render(<CardScreenshots pictures={PICTURES} alt="Elite"/>);
        fireEvent.pointerEnter(strip(container, 2));

        rerender(<CardScreenshots pictures={[{url: '/api/screenshots/7'}, {url: '/api/screenshots/8'}]} alt="Elite"/>);

        expect(screen.getByRole('img', {name: 'Elite'})).toHaveAttribute('src', '/api/screenshots/7');
    });

    it('stretches the screen of a machine to its aspect and keeps its points sharp; a picture stays as it is', () => {
        const {container} = render(<CardScreenshots pictures={[{url: '/api/screenshots/v6c/1', aspectRatio: 4 / 3}, {url: '/api/screenshots/png/2'}]} alt="Elite"/>);

        expect(screen.getByRole('img', {name: 'Elite'})).toHaveClass('screen');

        fireEvent.pointerEnter(strip(container, 1));

        expect(screen.getByRole('img', {name: 'Elite'})).not.toHaveClass('screen');
    });
});
