/** The ids of things kept in an order with one of them moved a place back (-1) or forth (1); at an end it stays. */
export function movedInOrder(ids: readonly string[], id: string, by: -1 | 1): readonly string[] {
    const from = ids.indexOf(id);
    const to = from + by;
    if (from < 0 || to < 0 || to >= ids.length) {
        return ids;
    }
    const moved = ids.filter((other) => other !== id);
    moved.splice(to, 0, id);
    return moved;
}
