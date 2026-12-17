# Quest Addons

Adds new quest book features for players and editing tools for quest makers using FTB Quests.

## New and tweaked features

### Quest book

- **Fluid recipes from buckets.** Clicking a bucket in an item task, item line or recipe link opens the recipes that make its fluid, as well as the ones that fill the bucket.
- **Claim Rewards links.** Clicking a quest in the Claim Rewards list opens it in the quest book.
- **NEI Features for JEI support.** Bookmark, chat link, pull from containers and autocraft work on any item in the quest book. Ctrl + C, Ctrl + X and Ctrl + D copy an item's name, ID or tags.
- **Quest search.** A search bar sits in the quest book's top-right corner, shown or hidden with the Search Quests side button. Search by title, description, subtitle or ID (with or without the `#`). Every word you type is matched, in any order.
    - Each result shows its chapter and the part of the description that matched, highlighted. Title matches come first.
    - An empty search box shows recently opened quests and the open chapter's quests. Use the arrow keys to move and Enter to open.

### Quest windows

- **Keep quests open.** Drag a quest window by its title bar, or press Keep Open, to keep it open while you browse. Kept windows stay where you put them and reopen with the book until you close them or leave the world.
- **Several quests open.** Kept windows let you open more quests at once, each with its own close button.
- **Close All Windows** is on the Keep Open button's right-click menu. Release puts the focused window back in the middle of the quest book.

### Dependencies

- **Outline on Go to Linked Quest.** Go to Linked Quest outlines the quest it takes you to for 3 seconds.

### Pinned quests

- **Highlighted items.** Items your pinned quests still need are highlighted in any open container.

## For pack authors

### Task types

- **Throughput task.** Needs an item, fluid or energy rate held for a set time, fed through a Task Screen. A rate window and grace period decide when it counts as missed, and the progress then resets or regresses. The screen and the task show the live rate.

### Themes

- **Theme editor.** The Theme Editor side button opens a panel beside the quest book that edits every theme property, and the book behind it changes as you edit.
    - Colours have a picker with an eyedropper, recent and theme colours, and a readability check for text. Icons and backgrounds are built layer by layer from colours, textures, items and outlines. Browse picks a game texture or a PNG from your computer, which is copied into the theme on save and into the pack with Write into the pack. Numbers have sliders.
    - Picker: click any part of the quest book, such as a quest, the chapter list or the quest window, and the list shows only the settings that change it.
    - Line designs: pick a dependency line from a grid of every built-in design, with search and moving previews.
    - Edits go to the whole book, one chapter, one quest or any section of the pack's theme. A note says when a pack section hides your value, with a button to edit it there.
    - Values the game cannot use, such as a missing texture or an unknown colour name, are flagged, and the Problems filter lists them.
    - Save keeps the theme for you alone in `config/questaddons/theme`. Unsaved changes survive a restart, and undo, presets, copy and paste work across the whole theme.
    - Write into the pack merges the theme into `kubejs/assets/ftbquests/ftb_quests_theme.txt` and reloads, for pack makers in edit mode.
- **Dependency outline.** `dependency_highlight_color` sets the outline's colour and `dependency_highlight_speed` how fast it pulses, `0` for steady. Both take theme selectors, so a chapter or quest can have its own.
- **Animated dependency lines.** A line texture with an `animation` section in its `.mcmeta` plays its frames all the time, and still scrolls while a quest is hovered.
- **Animated backgrounds.** A background texture with an `animation` section plays its frames too. Give it to the whole book or to one chapter.

### Built-in art

- **Dependency lines.** White designs, such as chain, rope and runes, take the theme's line colours. Full-colour ones, such as lava, redstone and vines, go with the Full-colour Lines preset.
- **Theme presets.** Textured themes such as Old Parchment, Dungeon Stone and Starfield, animated ones such as Night Sky, Cavern and Snowfall, and icon sets to put on top of any theme.
- **Quest shapes.** Shield, Skull, Flame and more, in the same Shape picker as the normal ones.
- **Quest frames.** Chapter images to put behind a quest, each drawn to fit the quest's shape: 24 still designs such as Gilded Crown, Golden Laurel and Sandstone Temple, and 10 moving ones such as Rift, Inferno and Wisps.
- **Magic circle parts.** Eight white rings and eight white centres to stack and colour into your own circle.
- **Chapter images.** Animated magic circles and scenes, runes, banners, signs, arrows, and step and warning badges. The frames, runes and decorations also come in white, to colour with the image's colour setting.
- **Fonts.** Runic, handwritten and header fonts for quest text.

### Editing quests

- **Grid scale snapping.** Moved quests snap to the quest book's Grid Scale, whatever their size.
- **Arrow keys** move the selected quests without picking them up first.
- **Quick Edit Properties.** Right-click a selected quest to edit the settings of every selected quest at once: shape, size, visibility, dependencies, dependency lines and misc. A setting the quests don't share reads Mixed.
- **Change Shape for All.** Right-click a selected quest to give every selected quest the same shape.
- **Clear one reward type.** Right-click a selected quest and pick Clear rewards from all to get a menu with All and each reward type the selection has, so you can remove just one type.
- **Shape picker.** Every quest shape setting opens a grid that shows what each shape looks like, with search.
- **Option menus.** Settings with more than two choices, such as Visual Preset, open a menu of every option when clicked instead of cycling through them.
- **Skip confirmations.** Hold Shift to skip any confirmation screen, or press Enter to accept one.
- **Toggle Optional.** Hover a task or quest and press the key to make it optional or required.
- **Split View.** Open a second chapter side by side or stacked, with both halves editable, from the Split View side button (right-click to stack) or its keys. It stays open through a trip to the recipe viewer.
- **Give Smart Filter.** Right-click a quest to get an FTB Filter System smart filter matching its item tasks. From your inventory, the Smart Filter key matches your hotbar, or your whole inventory with Shift.

### Commands

- **Give rewards.** `/ftbquests give_reward <players>` gives rewards without completing a quest. It takes `currency <amount>`, `roll <table> [rolls]`, `all <table>`, `choice <table>`, or `reward <id>` for any reward in the quest book. A choice opens a screen to pick from. Close it without picking and a Choose link stays in chat. The screen also opens again on the next login.

### Quest reviews

- **Review controller.** When packkit runs a quest review (`packkit quests cycle start`), a small bar at the top of the quest book opens each quest in turn on a timer. It has previous, pause and next buttons, and the time left on the current quest. Click the time to change how long each quest stays up. A collapsible list jumps to any quest in the review, and a pin keeps the bar on screen with the book closed. The stop button asks first unless you hold Shift.
    - **Quest Review button.** The button below Undo in the quest book's side buttons, shown in editing mode, starts a review from the game, without packkit. Paste quest IDs or chapter IDs (which add every quest in the chapter) and set the seconds on each quest.

## Description editor

- **Insert buttons** for keybindings, command links, copy links, fonts, inline and side images, and GuideMe and Patchouli links. Links, tooltips and formatting wrap the selected text, even inside existing JSON text. A selection over several lines wraps each line on its own. Quest, GuideMe and Patchouli links come with a Go to hover.
- **Fonts** come from a list that previews each one.
- **Add Note and Add Tip** put `&eNote&r: ` or `&7&o` at the cursor.
- **Search by mod.** Type `@` and a mod ID or name in a menu's search box to list only that mod's entries, as in JEI. Add more words to narrow it down, such as `@jei bookmark`.
- **JSON Fixer**, next to Convert to JSON, repairs broken JSON text lines: brackets, commas, quotes, unquoted keys, colons typed inside a key's quotes, colour names, old event formats and more. It turns codes like `&d` or `&#FF8800` into JSON styles, says what it changed, and selects the first line it couldn't fix.
- **JSON Remover**, next to the JSON Fixer, turns the JSON text lines under the cursor or selection back into plain text. Colours and styles become `&` codes, such as `&3` or `&l`, and links and hovers are dropped.
- **Dividers.** A `{@divider}` line draws a decorative line across the description, in a built-in design or one from a resource pack. The Insert Divider button sets its placement, width, colour, flip and sections, for both sides or each side on its own. On a line that already holds a divider, it edits that divider instead.
- **Animated dividers.** 39 built-in designs move, such as Nether Flame, Gear and Circuit and Hourglass. A divider texture with an `animation` section in its `.mcmeta` plays its frames too, block textures such as lava included. The ruler and the middle can each be held still.

## Images in descriptions

- **Inline images.** An `{image:...}` tag on a line with text sits inline like a word. Several can share a line, and it works inside JSON text as `{"text": "{image:...}"}`.
- **Side images.** `align:left` or `align:right` puts the image beside its paragraph with the text wrapping around it. `valign:top`, `valign:center` or `valign:bottom` sets its height in the paragraph.
- **Keep aspect.** `keep_aspect:true` fits the image inside its width and height without stretching it.
- **Animated WebP.** A `.webp` image plays its animation inline, beside a paragraph and as a chapter image on the quest map.
- **Smooth WebP.** `"blur": true` in the `texture` section of a `.webp` image's `.mcmeta` scales it smoothly instead of pixel by pixel, as a chapter image, inline or beside a paragraph.
- **Items and blocks.** `{image:item:minecraft:diamond ...}` draws an item or block as it looks in an inventory, with its tooltip on hover and its recipes on click.
- **Hover text and click actions** work as they do on a whole-line image.
- **Insert Inline Image and Insert Side Image** add images, items or blocks at the cursor, with a Keep aspect choice.

## FTB Quests fixes

- **Quest keys over chapter images.** Force complete, reset, delete and the other quest keys act on the quest under the cursor, not on a chapter image behind it.
- **Change Size for all on quest links.** A selected quest link takes the new size itself, instead of passing it to the quest it links to.
- **Change Size for all on big selections.** Every selected quest keeps its new size, not only the first 32.
- **Selections holding a chapter image.** The quest book no longer crashes when it reopens with a chapter image in the selection.
- **Numpad Enter** works wherever Enter does, such as Shift + Enter to save the text editor or the colour picker.

## Keybinds

Set them in Controls under Quest Addons. Editing keys need edit mode.

| Keybind | Default | What it does |
|---|---|---|
| Box Select | Left Shift | Hold and drag to select quests, as the middle mouse button does. |
| Move Selection | Left Shift | Hold and click a quest or chapter image to move the selection. |
| Toggle Optional | O | Makes the task or quest under the cursor optional or required. |
| Smart Filter | Numpad + | Gives a smart filter for the open quest, or for your hotbar from the inventory. |
| Split View | Numpad / | Opens a second chapter side by side. Press again to close. |
| Split View Stacked | Alt + Numpad / | Opens a second chapter above the current one. |
| Theme Editor | None | Opens or closes the theme editor in the quest book. |
| Description Editor: JSON Fixer | ` | Runs the JSON Fixer. |
| Description Editor: JSON Remover | None | Runs the JSON Remover. |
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
- **Client Only** in `config/questaddons-client.toml` makes the mod act as it does on a server without it. It detects that server on its own. The Throughput task cannot be added, and the per-task Bucket Opens Fluid Recipes setting is hidden while the pack-wide one still applies. Give Smart Filter still works with FTB Filter System on the server: in creative it goes into your inventory, as an op it runs `/give`, and otherwise it copies the filter text. `/ftbquests give_reward` needs the mod on the server, and a choice also needs it on the player's client.

## Optional mods

- **GuideMe** and **Patchouli**: Their link buttons.
- **FTB Filter System**: Smart filters (quest editing permission needed).

## Only on Minecraft 26.1.2

### Dependencies

- **Dependency panels.** Left-click View Dependencies or View Dependants to list those quests beside the quest window. The list shows pending quests or all of them. Click a quest to open it, or right-click to go to it. Dependants in another chapter show that chapter's name.
- **Outline dependencies on the map.** Right-click the View Dependencies or View Dependants arrow to outline them in each quest's own shape, including chapters and chapter groups that hold one. Right-click again to clear.

### Pinned quests

- **Icons.** Each quest and task shows its icon beside its progress.
- **Place it anywhere.** Drag the pin tracker by its title bar in the quest book, a container or a JEI recipe screen. It stays in that spot everywhere, over the world too. Right-click the title bar to reset it.
- **Clickable rows.** Click a quest to open it, or a task to see its JEI recipes. Shift-click a row to unpin its quest.
- **NEI Features for JEI on pinned tasks.** Its keys work on pinned item tasks and use the amount the task still needs.

### Description editor

- **Items and fluids.** One insert list covers both, with JEI, Items, Fluids and Inventory search modes. The name goes in with its icon on hover, and clicking it opens its recipes.
- **Recipe links.** Pick an item or fluid, then one of the recipes that make it, each shown with its machine's icon. The name goes in as a link to that recipe.
- **Live Preview** shows the finished description beside the text, at quest window width. It updates as you type, follows the page the cursor is on and shows hover text. Its key starts unbound.

### Keybinds

| Keybind | Default | What it does |
|---|---|---|
| Description Editor: Live Preview | None | Shows the finished description beside the text. |

### Settings

- **JSON Fixer rules** in `config/questaddons/json_fixer.json` add a pack's own find-and-replace rules (`"find"`, `"replace"`, and `"regex": true` for a pattern), and add or remove the keys the fixer reads as a click value. They apply on top of the built-in rules.

### Optional mods

- **JEI**: Recipe links and the JEI search mode for items and fluids.
- **FTB XMod Compat**: Opening recipes from item and fluid names, and GuideMe and Patchouli links.
- **NEI Features for JEI**: Its keys in the quest book and on pinned quests.

### FTB Quests fixes

- **View Quest Links.** Picking a link scrolls the map to it, instead of to a spot that uses its X position for both axes.
