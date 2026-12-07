import {afterEach, beforeEach, describe, expect, it, vi} from 'vitest';
import {act, render, screen} from '@testing-library/react';
import {ToastProvider, useToast} from './index';

/** Shows the message of the button it is pressed by. */
function Teller({message, tone}: {readonly message: string; readonly tone?: 'error'}) {
    const toast = useToast();
    return (
        <button type="button" onClick={() => {
            toast.show(message, tone);
        }}
        >
            {message}
        </button>
    );
}

function tell(message: string) {
    act(() => {
        screen.getByRole('button', {name: message}).click();
    });
}

describe(ToastProvider, () => {
    beforeEach(() => {
        vi.useFakeTimers();
    });

    afterEach(() => {
        vi.useRealTimers();
        vi.restoreAllMocks();
    });

    it('tells a message in the top layer, above any window on the page, and takes it away after a while', () => {
        const showPopover = vi.spyOn(HTMLElement.prototype, 'showPopover');
        render(<ToastProvider><Teller message="Screenshot saved"/></ToastProvider>);

        tell('Screenshot saved');

        const status = screen.getByRole('status');

        expect(status).toHaveTextContent('Screenshot saved');
        expect(status.closest('[popover]')).toHaveAttribute('popover', 'manual');
        expect(showPopover).toHaveBeenCalledWith();

        act(() => {
            vi.advanceTimersByTime(5000);
        });

        expect(screen.queryByText('Screenshot saved', {ignore: 'button'})).not.toBeInTheDocument();
    });

    it('tells an error as an alert', () => {
        render(<ToastProvider><Teller message="The screenshot was not saved" tone="error"/></ToastProvider>);

        tell('The screenshot was not saved');

        expect(screen.getByRole('alert')).toHaveTextContent('The screenshot was not saved');
    });

    it('tells every message, the newest last', () => {
        render(<ToastProvider><Teller message="First"/><Teller message="Second"/></ToastProvider>);

        tell('First');
        tell('Second');

        expect(screen.getAllByRole('status').map((one) => one.textContent)).toStrictEqual(['First', 'Second']);
    });

    it('fails outside its provider', () => {
        vi.spyOn(console, 'error').mockImplementation(() => undefined);

        expect(() => render(<Teller message="Lost"/>)).toThrow(/Toast/u);
    });
});
