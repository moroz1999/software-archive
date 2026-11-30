import {type ReactNode, useState} from 'react';
import {Link, useLocation} from 'react-router';
import {classNames} from '@/shared/lib/class-names';
import {useMediaQuery} from '@/shared/lib/screen';
import {Button} from '../button';
import {Drawer} from '../drawer';
import {MenuIcon} from '../icon';
import styles from './NavBar.module.css';

interface NavBarBrand {
    readonly src: string;
    readonly darkSrc: string;
    readonly alt: string;
    readonly width: number;
    readonly height: number;
    readonly href?: string;
}

export interface NavBarProps {
    /** Accessible name of the navigation. */
    readonly label: string;
    readonly children: ReactNode;
    /** Branding before the section links. */
    readonly brand?: NavBarBrand;
    /** Controls at the end of the bar, apart from the links. */
    readonly actions?: ReactNode;
    /** Controls before them that leave the bar for the panel of the menu on a screen narrower than 768px. */
    readonly secondaryActions?: ReactNode;
}

/**
 * Below it the links fit the bar no more and move into the panel of the menu: the widest bar, an administrator's in
 * Russian, needs about 1280px, and a scrollbar takes some more (docs/styles.md#breakpoints).
 */
const MENU_QUERY = '(max-width: 1319.98px)';

/** Below it the secondary controls fit the bar beside the menu button no more and move into its panel. */
const SECONDARY_IN_MENU_QUERY = '(max-width: 767.98px)';

/**
 * The bar of the app's sections over every page: a row of section links within the page width, controls at its end.
 * Where the links fit no more, they move into a panel at the left, opened by a menu button before the branding; on a
 * still narrower screen the secondary controls follow them.
 */
export function NavBar({label, children, brand, actions, secondaryActions}: NavBarProps) {
    const narrow = useMediaQuery(MENU_QUERY);
    const secondaryInMenu = useMediaQuery(SECONDARY_IN_MENU_QUERY) && narrow;
    const {key} = useLocation();
    // The panel is open at the address it was opened at: choosing a section, even the current one, is a navigation,
    // and the panel has done its job.
    const [openedAt, setOpenedAt] = useState<string | null>(null);
    const open = openedAt === key;

    const links = (
        <nav aria-label={label}>
            <ul className={narrow ? styles.panelList : styles.list}>{children}</ul>
        </nav>
    );
    return (
        <header className={styles.bar}>
            <div className={styles.row}>
                {narrow && (
                    <Button color="transparent" square ariaLabel={label} ariaHasPopup="dialog" ariaExpanded={open} onClick={() => {
                        setOpenedAt(key);
                    }}>
                        <MenuIcon/>
                    </Button>
                )}
                {brand !== undefined && <Brand {...brand}/>}
                {narrow ? <span className={styles.spacer}/> : links}
                {(actions !== undefined || (secondaryActions !== undefined && !secondaryInMenu)) && (
                    <div className={styles.actions}>
                        {!secondaryInMenu && secondaryActions}
                        {actions}
                    </div>
                )}
            </div>
            {narrow && (
                <Drawer open={open} modal side="start" title={label} onClose={() => {
                    setOpenedAt(null);
                }}>
                    <div className={styles.panel}>
                        {links}
                        {secondaryInMenu && secondaryActions}
                    </div>
                </Drawer>
            )}
        </header>
    );
}

function Brand({src, darkSrc, alt, width, height, href}: NavBarBrand) {
    const picture = (
        <picture>
            <source media="(prefers-color-scheme: dark)" srcSet={darkSrc}/>
            <img className={styles.brandImage} src={src} alt={alt} width={width} height={height}/>
        </picture>
    );
    return href === undefined ? picture : <Link to={href}>{picture}</Link>;
}

export interface NavBarLinkProps {
    readonly href: string;
    /** Current only on its own address, not on the addresses below it. */
    readonly end?: boolean;
    /** Another path prefix whose pages belong to this section. */
    readonly activePath?: string;
    readonly children: ReactNode;
}

/** A section of the bar; marked as current on its address and the addresses below it. */
export function NavBarLink({href, end = false, activePath, children}: NavBarLinkProps) {
    const {pathname} = useLocation();
    const section = activePath ?? href;
    const active = pathname === section || (!end && pathname.startsWith(`${section}/`));
    return (
        <li>
            <Link to={href} aria-current={active ? 'page' : undefined} className={classNames(styles.link, active && styles.active)}>
                {children}
            </Link>
        </li>
    );
}
