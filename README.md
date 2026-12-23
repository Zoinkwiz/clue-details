# Clue Details

This plugin provides additional details and overlays for clue scrolls. This can be particularly useful when juggling clues or for snowflake ironmen who can only do particular subsets of clues, allowing them to ignore ones they can't do.

**NOTE**: This plugin will only work for beginner and master clues after you have read them once. After that, the plugin should keep track of them as long as they are in your inventory, dropped by you, or banked.

![HxS6Axb](https://github.com/user-attachments/assets/b9c8799c-9210-4f46-82b6-7f339104d210)

## Marked Clues

There are configurable filter lists you can set up to enable highlighting of clues you've chosen. Use filters in the sidebar to easily find the clues you're interested in highlighting.

![Screenshot 2024-06-04 180612](https://github.com/Zoinkwiz/clue-regions/assets/29153234/d08ee01a-d8c0-4baf-9054-6fc9173af6cd)

You can also easily mark and unmark clues by shift-clicking one already on the floor or in your inventory.

![nLv28QX](https://github.com/user-attachments/assets/c059b2e2-c45f-4c83-becc-17bd6eda22fc)

As the hints appear if you hover over the menu option for a clue, it can make it easier to identify which clue is which in a big stack of clues.

## Overlays

The "Show hover text" toggle will provide an infobox letting you know the step's details when you hover over a clue scroll.

![8K3izqk](https://github.com/user-attachments/assets/a3b4a3f6-1844-4584-b701-f4d8dca7e334)

The "Show clue tags" toggle in the plugin's settings renders the details on the clue item in your inventory.

![365445045-736b3d09-62ac-4273-91c5-60b47a8e788f](https://github.com/user-attachments/assets/5b895aa2-0182-412f-9854-376abdaa228a)

- This is most useful when using shorthand details rather than with the default details. See link in Import/Export section.
- Text following the "Clue tag split sequence" configuration will be automatically split to the bottom of the clue item. The default is ":".

![365446878-169c15ad-f793-4c7d-af0c-a2b787f072f0](https://github.com/user-attachments/assets/cac24b71-74a8-4a13-94b7-6d61ae5d1813)

The "Show inventory overlay" toggle in the plugin's settings renders the details as an infobox for all clues in your inventory.

![365445046-c5c40aa4-b2d1-46a4-aa31-9ce609760bb6](https://github.com/user-attachments/assets/a1386cd7-7802-471f-92cd-9578688bda83)

The "Change ground item menu text" toggle in the plugin's settings adjusts the actual text of the clue item menu, so you don't even need to hover for details.

![Screenshot 2024-09-01 221305](https://github.com/user-attachments/assets/72685ba5-f441-4cac-b18c-6cc0ddf42d98)

The "Inventory tag clue scrolls" toggle applies inventory tags to clues in your inventory using configured clue colors.

![image](https://github.com/user-attachments/assets/ba9ca49f-df55-48c5-a112-5302ecef1683)

The "Inventory tag clue items" toggle applies inventory tags to configured items for each clue in your inventory.

![image](https://github.com/user-attachments/assets/3dc33f5b-f300-4614-b6bf-db7359f23ae5)

The "Highlight clue widgets" toggle highlights configured widgets on the user interface for each clue in your inventory using configured clue colors.

![image](https://github.com/user-attachments/assets/9a3a66bb-0476-4fdd-ae0e-76c63fd28078)

The "Show ground clues" toggle shows text overlay for ground clues, similar to the Ground Items plugin.

![ground_clues](https://github.com/user-attachments/assets/bb067da3-faaf-4d5f-a521-d1c3b030ab9b)

The "Show ground clue timers" toggle shows despawn timers for ground clues, similar to the Clue Juggling Timer plugin.

![ground_clue_timers](https://github.com/user-attachments/assets/73e70e22-a541-48a2-a9ef-92f324a8f38e)

- Shift + right-clicking the infobox will provide additional options for "Tracked Clues".
  - "Clear" will remove the clues on the associated world point from tracking. Loading the area with the clues will cause them to be tracked.
  - "Locate/Unlocate" adds or removes a world point from the world map indicating the location of the tracked clues.

Enable "Combine ground clue timers" to show one infobox for the tile with the next clue to despawn. Its tooltip includes clues from all enabled tracked tiles and respects the collapse-by-tier and collapse-by-step settings. When multiple tiles are combined, "Clear Oldest" and "Locate/Unlocate Oldest" act only on the tile shown by the timer.

## Editing clue details

### Text
You can edit the clue details shown to you, this can be done 3 different ways.
1. In the sidebar, right-click the clue hint you want to change and select "Edit text".
2. Shift+right-click on a clue in your inventory, then select the "Clue details" option.
3. Via Import/Export. See below.

Input the next text you want shown for it, and then submit. It will now be what is shown to you for the specific clue.

### Colors
You can edit the clue details colors shown to you, this can be done 2 different ways.
1. In the sidebar, right-click the clue hint you want to change and select "Edit color".
2. Via Import/Export in RGB Hexadecimal format. See below.

Colors will now be updated for the specific clue depending on the configuration toggles shown below.

Updating colors for the Ground Items and Inventory Tags plugins is also supported. 

- Enable the "Overwrite ..." configuration option(s) in the "Overlay Colors" section.
    - This is applied only at the time the colors are edited/imported.
    - Does not apply to Beginner and Master clues.
    - Resetting Ground Items and Inventory Tags colors can be done by resetting clue color or setting color to #FFFFFF with the relevant settings enabled.

### Items
You can edit the clue details items for each clue, this can be done 3 different ways.
1. If you have the clue in your inventory for which you would like to inventory tag an item:
    - Right-click the desired inventory item and choose "Add" or "Remove" for the clue via the option specifying its tier.
2. In the sidebar, right-click the clue you want to change the inventory tagged items for and select "Add items" or "Remove items".
3. Via Import/Export. See below.

### Batch Editing
Edits can be made to all currently filtered clues from the sidebar, using the "Edit filtered details" menu (pencil icon). The following functions are supported:
 - Replace text: Replaces all occurrences of the first text in the currently filtered clues with the second text.
 - Set color: Sets the color for all currently filtered clues.
 - Replace color: Sets the color for only the currently filtered clues which have the selected color.
 - Add items: Adds inventory tagging to the selected items for all currently filtered clues.
 - Remove items: Removes inventory tagging for the selected items from all currently filtered clues.
 - Replace item: Replaces the selected item with one or more other items for the currently filtered clues which have it inventory tagged.

## Import/Export clue details

You can share your edited clue detail text, colors, and items, or import from someone else via the import and export buttons at the top of the sidebar.

Export and reset apply to the clues currently listed in the sidebar, including the search, tier, region, and marked-clue filters. When importing, select "Import all" to import all details from the clipboard, or select "Import for currently filtered clues only" to import only details matching the currently filtered clues. Imports accept either a single clue detail object or an array; exporting one customised clue produces a single object.

![import_button](https://github.com/user-attachments/assets/b669c376-37a2-4f42-a734-de170227cba6)

You can find custom clue details examples at https://thelope.github.io/clue-tags/details/.

## Bank filter

Adds a button to the bank that filters to configured items for the clues currently in your inventory.

![bank_filter](https://github.com/user-attachments/assets/d2cad801-2bba-4793-963f-542f4cc8a39e)

Items are grouped into sections named after the clue text (or a generic tier name if unread), separated by dividers, using the same items you configure via [Items](#items) above.

- The "Show bank filter" toggle in the plugin's settings enables or disables the button. The button itself only shows up while you actually have relevant clues to filter for.
- The "Include banked clues in filter" toggle includes clues in your bank in the filter. In this case the clue scroll itself is included too, since it still needs withdrawing.
- The "Filter hotkey" configuration option lets you set a hotkey to toggle the filter, equivalent to clicking the button.

## Helpers

### Three-stepper saver
Allows you to set a three-step master clue you wish to save, removing the ability to combine torn scrolls when the set clue is in your inventory.

### Elite Sherlock saver
Allows you to set a sherlock elite clue you wish to save, removing the ability to talk to Sherlock when the set clue is in your inventory.

### Fairy ring auto-scroll
Automatically scrolls the fairy ring interface to a code if one found in your current clue detail text.

## Other Plugins

On its own, Clue Details is unable to identify individual Hot Cold clue steps, and instead will provide a single hint for all.

However, if you have the [Hot Cold Helper](https://runelite.net/plugin-hub/show/hot-cold-helper) plugin installed, Hot Cold clue steps will be automatically identified once you have solved the Hot Cold location.
