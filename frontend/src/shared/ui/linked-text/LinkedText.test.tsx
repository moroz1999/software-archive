import {describe, expect, it} from 'vitest';
import {render, screen} from '@testing-library/react';
import {MemoryRouter} from 'react-router';
import {LinkedText} from './LinkedText';

describe(LinkedText, () => {
    it('makes links of the web addresses, leaving the punctuation after them to the text', () => {
        render(<MemoryRouter><LinkedText text="Maps: https://example.org/elite/, and http://zx.net/a?b=1."/></MemoryRouter>);

        expect(screen.getByRole('link', {name: 'https://example.org/elite/'})).toHaveAttribute('href', 'https://example.org/elite/');
        expect(screen.getByRole('link', {name: 'http://zx.net/a?b=1'})).toHaveAttribute('href', 'http://zx.net/a?b=1');
    });

    it('shows markup as written and keeps the line breaks', () => {
        const {container} = render(<LinkedText text={'<b>bold</b>\nnext line'}/>);

        expect(container.firstElementChild).toHaveTextContent('<b>bold</b> next line', {normalizeWhitespace: true});
        expect(container.querySelector('b')).toBeNull();
        expect(container.firstElementChild?.className).toContain('text');
    });
});
