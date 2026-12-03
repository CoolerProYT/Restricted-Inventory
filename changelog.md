## 26.2.0.9
- Added `bannedItems`, the other way around from `restrictedSlots`: an item may only sit in the slots a ban allows, and the slots it is kept out of stay open to every other item.

## 26.2.0.8
- Shift-clicking an item (from any container, or within the player's own inventory) now sends it straight to its designated restricted slot first, instead of landing in whatever unrestricted slot happens to come first
- If the designated slot can't hold the whole stack, the leftover still spills into the rest of the inventory as before
