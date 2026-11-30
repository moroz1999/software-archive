import {afterEach, describe, expect, it, vi} from 'vitest';
import {render, screen, within} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import {MemoryRouter, useLocation} from 'react-router';
import {NavBar, NavBarLink} from './NavBar';

function renderAt(path: string) {
    render(
        <MemoryRouter initialEntries={[path]}>
            <NavBar label="Main">
                <NavBarLink href="/" end>Home</NavBarLink>
                <NavBarLink href="/authors">Authors</NavBarLink>
            </NavBar>
        </MemoryRouter>,
    );
}

/** A screen narrower than 1320px, where the links fit the bar no more, and maybe narrower than 768px too; or a wider one. */
function stubScreen(narrow: boolean, phone = false) {
    vi.stubGlobal('matchMedia', vi.fn<(query: string) => unknown>((query) => ({
        matches: (narrow && query === '(max-width: 1319.98px)') || (phone && query === '(max-width: 767.98px)'),
        media: query,
        addEventListener: vi.fn<() => void>(),
        removeEventListener: vi.fn<() => void>(),
    })));
}

function Address() {
    return <output aria-label="Address">{useLocation().pathname}</output>;
}

function renderNarrowAt(path: string, phone = false) {
    stubScreen(true, phone);
    render(
        <MemoryRouter initialEntries={[path]}>
            <NavBar
                label="Main"
                brand={{src: '/light.svg', darkSrc: '/dark.svg', alt: 'Archive', width: 95, height: 36, href: '/'}}
                actions={<span>Switch</span>}
                secondaryActions={<span>Language</span>}
            >
                <NavBarLink href="/" end>Home</NavBarLink>
                <NavBarLink href="/authors">Authors</NavBarLink>
            </NavBar>
            <Address/>
        </MemoryRouter>,
    );
}

describe(NavBar, () => {
    afterEach(() => {
        vi.unstubAllGlobals();
    });

    it('keeps the sections in the bar on a screen of 1320px and wider, with no menu button', () => {
        stubScreen(false);
        renderAt('/');

        expect(screen.getByRole('link', {name: 'Authors'})).toBeInTheDocument();
        expect(screen.queryByRole('button', {name: 'Main'})).not.toBeInTheDocument();
    });

    it('puts the sections behind a menu button before the logo on a narrower screen, keeping the controls', () => {
        renderNarrowAt('/');

        const menu = screen.getByRole('button', {name: 'Main'});

        expect(menu).toHaveAttribute('aria-expanded', 'false');
        expect(menu).toAppearBefore(screen.getByRole('link', {name: 'Archive'}));
        expect(screen.queryByRole('link', {name: 'Authors'})).not.toBeInTheDocument();
        expect(screen.getByText('Switch')).toBeInTheDocument();
        expect(screen.getByText('Language')).toBeInTheDocument();
    });

    it('moves the secondary controls from the bar into the panel on a screen narrower than 768px', async () => {
        renderNarrowAt('/', true);

        expect(screen.queryByText('Language')).not.toBeInTheDocument();
        expect(screen.getByText('Switch')).toBeInTheDocument();

        await userEvent.click(screen.getByRole('button', {name: 'Main'}));

        expect(within(screen.getByRole('dialog', {name: 'Main'})).getByText('Language')).toBeInTheDocument();
    });

    it('opens the sections in a panel at the left, the current one marked', async () => {
        renderNarrowAt('/authors/42');

        await userEvent.click(screen.getByRole('button', {name: 'Main'}));
        const panel = screen.getByRole('dialog', {name: 'Main'});

        expect(panel).toHaveAttribute('aria-modal', 'true');
        expect(within(panel).getByRole('navigation', {name: 'Main'})).toBeInTheDocument();
        expect(within(panel).getByRole('link', {name: 'Authors'})).toHaveAttribute('aria-current', 'page');
        expect(within(panel).getByRole('link', {name: 'Home'})).not.toHaveAttribute('aria-current');
    });

    it('closes the panel once a section is chosen and opens the section', async () => {
        renderNarrowAt('/');

        await userEvent.click(screen.getByRole('button', {name: 'Main'}));
        await userEvent.click(within(screen.getByRole('dialog', {name: 'Main'})).getByRole('link', {name: 'Authors'}));

        expect(screen.queryByRole('dialog', {name: 'Main'})).not.toBeInTheDocument();
        expect(screen.getByRole('status', {name: 'Address'})).toHaveTextContent('/authors');
    });

    it('closes the panel by Escape, leaving the page where it was', async () => {
        renderNarrowAt('/');

        await userEvent.click(screen.getByRole('button', {name: 'Main'}));
        await userEvent.keyboard('{Escape}');

        expect(screen.queryByRole('dialog', {name: 'Main'})).not.toBeInTheDocument();
        expect(screen.getByRole('button', {name: 'Main'})).toHaveAttribute('aria-expanded', 'false');
    });

    it('provides a separate logo image for visitors who prefer a dark theme', () => {
        render(
            <MemoryRouter>
                <NavBar label="Main" brand={{src: '/light.svg', darkSrc: '/dark.svg', alt: 'Archive', width: 95, height: 36}}>
                    <NavBarLink href="/">Home</NavBarLink>
                </NavBar>
            </MemoryRouter>,
        );

        const logo = screen.getByRole('img', {name: 'Archive'});
        const darkLogo = logo.closest('picture')?.querySelector('source[media="(prefers-color-scheme: dark)"]');

        expect(logo).toHaveAttribute('src', '/light.svg');
        expect(darkLogo).toHaveAttribute('srcset', '/dark.svg');
    });

    it('is a labelled navigation with a list of links', () => {
        renderAt('/');

        expect(screen.getByRole('navigation', {name: 'Main'})).toBeInTheDocument();
        expect(screen.getAllByRole('listitem')).toHaveLength(2);
        expect(screen.getByRole('link', {name: 'Authors'})).toHaveAttribute('href', '/authors');
    });

    it('gives the logo, navigation and controls separate places in the header row', () => {
        render(
            <MemoryRouter>
                <NavBar label="Main" brand={{src: '/light.svg', darkSrc: '/dark.svg', alt: 'Archive', width: 95, height: 36, href: '/'}} actions={<span>Switch</span>}>
                    <NavBarLink href="/">Home</NavBarLink>
                </NavBar>
            </MemoryRouter>,
        );

        const logo = screen.getByRole('link', {name: 'Archive'});
        const navigation = screen.getByRole('navigation', {name: 'Main'});
        const controls = screen.getByText('Switch');

        expect(navigation.parentElement).toBe(logo.parentElement);
        expect(navigation.parentElement).toBe(controls.parentElement?.parentElement);
        expect(logo).toAppearBefore(navigation);
        expect(navigation).toAppearBefore(controls);
    });

    it('marks the link of the current section, including the pages inside it', () => {
        renderAt('/authors/42');

        expect(screen.getByRole('link', {name: 'Authors'})).toHaveAttribute('aria-current', 'page');
        expect(screen.getByRole('link', {name: 'Authors'})).toHaveClass('link', 'active');
        expect(screen.getByRole('link', {name: 'Home'})).not.toHaveAttribute('aria-current');
    });

    it('marks an end link only on its own address', () => {
        renderAt('/');

        expect(screen.getByRole('link', {name: 'Home'})).toHaveAttribute('aria-current', 'page');
        expect(screen.getByRole('link', {name: 'Authors'})).not.toHaveClass('active');
    });
});
