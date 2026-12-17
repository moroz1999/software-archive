import {describe, expect, it} from 'vitest';
import {render, screen} from '@testing-library/react';
import {Preformatted} from './Preformatted';

describe(Preformatted, () => {
    it('keeps every space and line break of the text', () => {
        render(<Preformatted>{'  ELITE\n\n  Press any key'}</Preformatted>);

        expect(screen.getByText(/Press any key/u).textContent).toBe('  ELITE\n\n  Press any key');
    });
});
