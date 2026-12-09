# Banned items

`bannedItems` is the mirror image of [`restrictedSlots`](/reference/configuration). A restricted slot
says *what one slot accepts*; a ban says *where one item is allowed to sit*.

The difference matters when you want a rule about an item rather than about a slot. "Weapons only in
the first three hotbar slots" is impossible to write as slot rules, because it would mean listing
every non-weapon item in the game for the other thirty-three slots. As a ban it is four lines.

::: info Availability
| Minecraft | First build with banned items |
| --- | --- |
| 1.20.1 | 20.1.13 |
| 1.21.1 | 21.1.13 |
| 1.21.11 | 21.11.1 |
| 26.1.2 | 26.1.2.9 |
| 26.2 | 26.2.0.9 |
| 26.3 | 26.3.0.2 |
| 26.4 | 26.4.0.0 |

Older builds reject the `bannedItems` key and reset it to its default.
:::

## The weapons example

```json
{
  "bannedItems": {
    "weapons": {
      "entries": ["#minecraft:swords", "#minecraft:axes"],
      "allowedSlots": "0-2"
    }
  }
}
```

Swords and axes can now only be carried in hotbar slots 0, 1 and 2. Every other slot refuses them —
by hand, by shift-click, and when picking items up off the ground.

Slots 0 to 2 are **not** reserved: any other item still goes there as normal. That is the whole point
of a ban. To also reserve those slots for weapons alone, add `restrictedSlots` rules on top.

## Fields

| Field | Required | Meaning |
| --- | --- | --- |
| `entries` | yes | What the ban covers. A list of the same values a slot rule accepts: item IDs, `#tags`, item + variant objects, or `{"group": "..."}` |
| `allowedSlots` | one of the two | The only slots a covered item may sit in. Every slot outside this set refuses it |
| `bannedSlots` | one of the two | Slots a covered item may **not** sit in. Every other slot accepts it |

At least one of `allowedSlots` and `bannedSlots` must be present, or the ban is rejected. Giving both
applies both: the item must be inside `allowedSlots` **and** outside `bannedSlots`.

The map key (`"weapons"` above) is a name of your choosing. It is not referenced anywhere; it exists
so that a log warning about a broken ban can tell you which one it means.

## Slot sets

`allowedSlots` and `bannedSlots` accept:

| Value | Slots |
| --- | --- |
| `4` | Just slot 4 |
| `"0-2"` | Slots 0, 1 and 2 |
| `["0-2", 9, "27-35"]` | Any mix of single slots and ranges |

Indices are the same 0–35 used everywhere else — see [slot numbering](/reference/configuration#slot-numbering).
Hold **Tab** in an inventory screen to read them off your own inventory.

A range counts upwards, so `"2-0"` is rejected rather than silently reversed.

## Reusing a group

A ban entry accepts `{"group": "..."}`, so a [group](/reference/groups) written for slot rules can be
banned without repeating it:

```json
{
  "groups": {
    "guns": {
      "entries": [
        { "item": "tacz:modern_kinetic_gun", "components": { "tacz:gun_id": "tacz:m4a1" } },
        { "item": "tacz:modern_kinetic_gun", "components": { "tacz:gun_id": "tacz:ak47" } }
      ]
    }
  },
  "bannedItems": {
    "guns-on-hotbar-only": {
      "entries": [{ "group": "restrictedinventory:guns" }],
      "allowedSlots": "0-8"
    }
  }
}
```

A ban pointing at a group that does not exist covers nothing, and says so in the log on load.

## Banning an item outright

`"bannedSlots": "0-35"` keeps an item out of the player inventory altogether. It cannot be placed in
any slot and it is not picked up off the ground — the stack stays where it is. There is no shorthand
for this on purpose: a total ban is worth writing out, because an item nobody can carry is easy to
mistake for a broken config.

## How bans and slot rules combine

Both are checked, and both have to pass:

- A ban keeps a covered item out of its slots even if a `restrictedSlots` rule there would accept it.
- A slot rule still turns away items it does not list, ban or no ban.

So a contradictory pair — slot 20 restricted to diamond swords, swords banned outside `0-2` — leaves
slot 20 accepting nothing, and draws its ghost icon as usual. The log does not flag this, because the
two keys are read independently.

## What a ban covers

Bans apply to the 36 main inventory slots, the same range the rest of the mod works on. The armor
slots, the offhand slot and the crafting grid are left alone, and so is every other container — a
banned item can still be stored in a chest or carried in a backpack mod's inventory.

Bans come from the server's common config and apply to every player, including players matched by
[team or tag rules](/reference/teams-and-tags). They are not part of a team profile and are not
affected by `useClientRestriction`, so a pack's ban cannot be edited away client-side.

## Pickup behaviour

Picking an item up looks for a home in this order, skipping any slot a ban closes to it:

1. A slot already holding the same item with room to spare
2. An empty slot whose `restrictedSlots` rule accepts the item
3. Any empty unrestricted slot

If a ban closes every slot that would otherwise have taken the item, the pickup fails and the item
stays on the ground, exactly as it does when the inventory is full.
