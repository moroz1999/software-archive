/** The day of a moment in words of the interface language ("4 March 2026", "4 марта 2026 г."). */
export function dayText(moment: string, language: string): string {
    const locale = language.toLowerCase().startsWith('ru') ? 'ru-RU' : 'en-GB';
    return new Intl.DateTimeFormat(locale, {day: 'numeric', month: 'long', year: 'numeric', timeZone: 'UTC'}).format(new Date(moment));
}

/** The day and the time of a moment in the reader's time zone ("28 November 2026, 10:00", "28 ноября 2026 г., 10:00"). */
export function momentText(moment: string, language: string): string {
    const locale = language.toLowerCase().startsWith('ru') ? 'ru-RU' : 'en-GB';
    return new Intl.DateTimeFormat(locale, {day: 'numeric', month: 'long', year: 'numeric', hour: '2-digit', minute: '2-digit'}).format(new Date(moment));
}
