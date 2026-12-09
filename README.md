# Quest Addons

Adds new quest book features for players and editing tools for quest makers using FTB Quests.

## New and Tweaked Features

### Quest book

- **Quest search tweaks.** A Search Quests button now sits in the quest book's side buttons. Search by title, description, subtitle or ID (with or without the `#`), with every word typed matched in any order.
    - Each result shows its chapter and the part of the description that matched, with highlights, and prioritizing title matches.
    - With an empty search box it shows recently-opened quests and the open chapter's quests. Use the arrow keys to move and Enter to open.
- **Fluid recipes from buckets.** Clicking a bucket in an item task, item name or recipe link can directly open the recipes that make the fluid, not just recipes that fill the buckets.
- **Claim Rewards links.** Clicking a quest in the Claim Rewards list opens it in the quest book.

### Quest windows

- **Keep quests open.** Drag a quest window by its title bar, or press Keep Open, to keep it open while you browse. Kept windows stay where you put them and reopen with the book until you close them or leave the world.
- **Several quests open.** Moving quests around allows you to browse the book and open more quests at once, each with its own close button.
- **Close All Windows** is on the Keep Open button's right-click menu. Release puts the focused window back in the middle of the quest book.

### Dependencies (Coming to FTBQ)

- **Dependency panels.** Left-click View Dependencies or View Dependants to list those quests beside the quest window, showing pending ones or all of them. Click a quest to open it, or right-click to go to it. Dependants in another chapter show its name.
- **Outline dependencies on the map.** Right-click the View Dependencies or View Dependants arrow to outline them in each quest's own shape, including chapters and chapter groups that hold one. Right-click again to clear.
- **Outline on Go to Linked Quest.** Go to Linked Quest outlines the quest it takes you to for 3 seconds.

### Pinned quests

- **Icon display** for each quest and task, beside their progress.
- **Place it anywhere.** Drag the pin tracker by its title bar in the quest book, a container or a JEI recipe screen. It stays in that spot everywhere, over the world too. Right-click the title bar to reset it. It works like the quest window, so you can click a quest to open it and click a task to see its JEI recipes, or Shift-click it to unpin it.
- **Highlighted items.** Items your unfinished tasks need are highlighted in any open container.
- **NEI Features for JEI support.** Bookmark, chat link, pull from containers and autocraft work on pinned item tasks and any item in the quest book. On a pinned task, they use the amount the task still needs. Ctrl + C, Ctrl + X and Ctrl + D copy an item's name, ID or tags.

## For pack authors

### Task types

- **Throughput task.** Needs an item, fluid or energy rate held for a set time, fed through a Task Screen. A rate window and grace period decide when it counts as missed, and the progress then resets or regresses. The screen and the task show the live rate.

### Themes

- **Dependency outline.** `dependency_highlight_color` sets the outline's colour and `dependency_highlight_speed` how fast it pulses, `0` for steady. Both take theme selectors, so a chapter or quest can have its own.

### Editing quests

- **Grid scale snapping.** Moved quests snap to the quest book's Grid Scale, whatever their size.
- **Arrow keys** move quest selection without having to pick them up first.
- **Quick Edit Properties.** Right-click a selected quest to change shape, size, visibility, dependency, dependency line and misc settings on every selected quest at once. A setting the quests don't share reads Mixed.
- **Change Shape for All.** Right-click a selected quest to give every selected quest the same shape.
- **Clear one reward type.** Right-click a selected quest and pick Clear rewards from all to get a menu with All and each reward type the selection has, so you can remove just one type.
- **Option menus.** Settings with more than two choices, such as Shape or Visual Preset, open a menu of every option when clicked instead of cycling through them.
- **Skip confirmations.** Hold Shift to skip any confirmation screen, or press Enter to accept one.
- **Toggle Optional.** Hover a task or quest and press the key to make it optional or required.
- **Split View.** Open a second chapter side by side or stacked, with both halves editable. It stays open through a trip to the recipe viewer.
- **Give Smart Filter.** Right-click a quest to get an FTB Filter System smart filter matching its item tasks. From your inventory, the Smart Filter key matches your hotbar, or your whole inventory with Shift.

### Commands

- **Give rewards.** `/ftbquests give_reward <players>` hands out the reward types no other command can: `currency <amount>`, `roll <table> [rolls]`, `all <table>`, `choice <table>`, or `reward <id>` for any reward in the quest book, without completing its quest. A choice opens a screen to pick from. Closed without a pick, it leaves a Choose link in chat and opens again on the next login.

### Quest reviews

- **Review controller.** When packkit runs a quest review (`packkit quests cycle start`), a small bar at the top of the quest book opens each quest in turn on a timer. It has previous, pause and next, the time left on the current quest (click it to change how long each quest stays up), a collapsible list of every quest in the review to jump to, a pin that keeps it on screen when the book is closed, and a stop button that asks first unless you hold Shift.
    - **Quest Review button.** The button below Undo in the quest book's side buttons, shown in editing mode, opens a menu where you paste quest IDs (or chapter IDs, which add every quest in the chapter), set the seconds on each quest and start a review from the game, without packkit.

## Description editor

- **Insert buttons** for keybindings, items and fluids, command links, copy links, fonts, inline and side images, recipe links, and GuideMe and Patchouli links. Links and tooltips wrap the selected text, even inside existing JSON text.
- **Items and fluids** are picked from one list with JEI, Items, Fluids and Inventory search modes. The name goes in with a tooltip showing its icon, and clicking it opens its recipes.
- **Recipe links.** Pick an item or fluid, then one recipe that makes it, shown with its machine's icon. The name goes in as a link to that recipe.
- **Fonts** come from a list that previews each one.
- **Add Note and Add Tip** put `&eNote&r: ` or `&7&o` at the cursor.
- **Live Preview** shows the rendered description beside the text at quest window width. It updates as you type, follows the cursor's page and shows hover text.
- **JSON Fixer**, next to Convert to JSON, repairs broken JSON text lines: brackets, commas, quotes, unquoted keys, colour names, old event formats and more. It turns codes like `&d` or `&#FF8800` into JSON styles, says what it changed, and selects the first line it couldn't fix.

## Images in descriptions

- **Inline images.** An `{image:...}` tag on a line with text sits inline like a word. Several can share a line, and it works inside JSON text as `{"text": "{image:...}"}`.
- **Side images.** `align:left` or `align:right` puts the image beside its paragraph with the text wrapping around it. `valign:top`, `valign:center` or `valign:bottom` sets its height in the paragraph.
- **Keep aspect.** `keep_aspect:true` fits the image inside its width and height without stretching it.
- **Animated WebP.** A `.webp` image plays its animation inline, beside a paragraph and as a chapter image on the quest map.
- **Items and blocks.** `{image:item:minecraft:diamond ...}` draws an item or block as it looks in an inventory, with its tooltip on hover and its recipes on click.
- **Hover text and click actions** work as they do on a whole-line image.
- **Insert Inline Image and Insert Side Image** add images, items or blocks at the cursor, with a Keep aspect choice.


## Keybinds

Set them in Controls under Quest Addons. The description editor keys start unbound, and editing keys need edit mode.

| Keybind | Default | What it does |
|---|---|---|
| Box Select | Left Shift | Hold and drag to select quests (what middle mouse button does natively). |
| Move Selection | Left Shift | Hold and click a quest or chapter image to move the selection. |
| Toggle Optional | O | Makes the task or quest under the cursor optional or required. |
| Smart Filter | Numpad + | Gives a smart filter for the open quest, or for your hotbar from the inventory. |
| Split View | Numpad / | Opens a second chapter side by side. Press again to close. |
| Split View Stacked | Alt + Numpad / | Opens a second chapter above the current one. |
| Description Editor: JSON Fixer | ` | Runs the JSON Fixer. |
| Description Editor: Live Preview | None | Shows or hides the Live Preview. |
| Quest Review: Pause | P | Pauses the quest review. Only counts while a review runs. |
| Quest Review: Resume | R | Resumes the quest review, and reopens the quest book when it is closed. |
| Quest Review: Next Quest | N | Moves the review to the next quest. |
| Quest Review: Previous Quest | None | Moves the review back one quest. |
| Description Editor: Add Note | Alt + N | Puts `&eNote&r: ` at the cursor. |
| Description Editor: Add Tip | Alt + . | Puts `&7&o` at the cursor. |
| Description Editor: Insert ... | Key Name Alt + K, Command Link Alt + C, Copy Link Alt + L, GuideMe Link Alt + G, Patchouli Link Alt + P, the rest None | Opens that insert button. |

## Settings

All start on except Client Only.

- **Show Search Bar**, **Outline Quest on Go to Linked Quest** and **Quest Link Outline Seconds** are under Quest Addons in FTB Quests' client settings.
- **Bucket Opens Fluid Recipes** is set for the whole pack in `config/questaddons-client.toml`, and per item task as Default, True or False.
- **Client Only** in `config/questaddons-client.toml` makes the mod act as it does on a server without it, which it detects on its own. The Throughput task cannot be added, and the per-task Bucket Opens Fluid Recipes setting is hidden while the pack-wide one still applies. Give Smart Filter still works with FTB Filter System on the server: in creative it goes into your inventory, as an op it runs `/give`, and otherwise it copies the filter text. `/ftbquests give_reward` needs the mod on the server, and a choice also needs it on the player's client.
- **JSON Fixer rules** in `config/questaddons/json_fixer.json` add a pack's own find-and-replace rules (`"find"`, `"replace"`, and `"regex": true` for a pattern), and add or remove the keys the fixer reads as a click value. They apply on top of the built-in rules.

## Optional mods

- **JEI**: Recipe links and the JEI search mode for items and fluids.
- **FTB XMod Compat**: Opening recipes from item and fluid names, and GuideMe and Patchouli links.
- **GuideMe** and **Patchouli**: Their link buttons.
- **FTB Filter System**: Smart filters (quest editing permission needed).
- **NEI Features for JEI**: Its keys in the quest book and pinned quests.
