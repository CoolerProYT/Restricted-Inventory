# How restrictions work

RestrictedInventory checks rules at the points where Minecraft normally validates placement and adds picked-up items.

## Manual placement

When a player tries to place a stack into a restricted slot, the item must match the configured item or tag. If the rule contains a component or NBT filter, that variant data must match as well.

A rule pointing at a [restriction group](/reference/groups) matches when any single entry in that group does.

A [ban](/reference/banned-items) can refuse a slot that carries no rule at all. Bans and slot rules are read from separate config keys and checked independently, so both have to pass.

## Pickups and automatic routing

Picked-up items try their eligible restricted slots first. If no matching restricted slot has room, Minecraft falls back to unrestricted inventory slots. A restriction therefore reserves a destination without preventing the player from collecting that item elsewhere when the reserved slot is full.

Slots a [ban](/reference/banned-items) closes to an item are skipped at every step of that search, the unrestricted fallback included. If a ban closes every slot that would otherwise have taken the item, the pickup fails and the item stays on the ground, exactly as it does when the inventory is full.

## Banned items

A slot rule says what one slot accepts. A [ban](/reference/banned-items) says where one item is allowed to sit — the only way to express a rule like "weapons only in the first three hotbar slots", which as slot rules would mean listing every non-weapon item in the game for the other thirty-three slots.

Bans are enforced at the same points as slot rules: manual placement, shift-click, hotbar number-key swaps, and pickup routing. They cover the same 36 slots, and they draw no ghost preview, because a ban closes a slot rather than reserving it — every item the ban does not cover still goes there as normal.

## Visual feedback

Empty restricted slots render a dimmed ghost preview. Tag rules and group rules cycle through their members so the player can see examples of valid items.

<div class="ri-inline">
  <ItemSlot id="minecraft:shield" ghost label="Empty, reserved for a shield" />
  <ItemSlot id="minecraft:shield" label="Shield in place" />
  <ItemSlot id="#minecraft:swords" ghost label="Any sword (cycles)" />
</div>
 Hold **Tab** to display inventory indices when `showSlotIndex` is enabled.

A rule can pin that preview to one exact stack with `display`. Rendering is decided separately from matching, so a `display` never widens or narrows what the slot accepts. See [groups and displays](/reference/groups).

## Rule priority

Each slot has at most one rule. A variant filter adds precision to its item or tag; it does not create a second independent rule. See [variant filters](/reference/component-filters) for the version-specific stored format.

Bans sit outside this. They are read from the server's common config, apply to every player, and are checked on top of whichever ruleset was selected.

Which ruleset a slot's rule comes from is decided before any of this. By default that is the one shared `restrictedSlots`, or the player's own set under `useClientRestriction`. With [teams and tags](/reference/teams-and-tags) enabled, a player matched by a scoreboard team or entity tag uses that ruleset instead, and the shared one becomes a fallback for everyone who matches nothing.
