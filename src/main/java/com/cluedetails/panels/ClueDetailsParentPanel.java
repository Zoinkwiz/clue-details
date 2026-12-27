/*
 * Copyright (c) 2024, Zoinkwiz <https://github.com/Zoinkwiz>
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.cluedetails.panels;

import com.cluedetails.*;
import com.cluedetails.ClueDetailsConfig.*;

import static com.cluedetails.ClueDetailsConfig.GROUP;
import com.google.gson.Gson;

import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ItemEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.border.TitledBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import lombok.Getter;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.ChatMessageType;
import net.runelite.client.chat.QueuedMessage;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.components.IconTextField;
import net.runelite.client.ui.components.colorpicker.RuneliteColorPicker;
import net.runelite.client.util.ImageUtil;

@Slf4j
public class ClueDetailsParentPanel extends PluginPanel
{
	JPanel searchCluesPanel = new JPanel();
	private JComboBox<Enum> tierFilterDropdown, regionFilterDropdown, orderDropdown;

	public static final int DROPDOWN_HEIGHT = 26;

	private ClueTableModel clueTableModel;
	private JTable clueTable;
	@Getter
	private int hoveredRow = -1;
	private int rightClickedRow = -1;
	private final IconTextField searchBar = new IconTextField();
	private List<ListItem> allClues = new ArrayList<>();

	private ConfigManager configManager;

	private Gson gson;

	private CluePreferenceManager cluePreferenceManager;
	private ClueDetailsSharingManager clueDetailsSharingManager;
	private final ClueDetailsPlugin plugin;
	private final ClueDetailsConfig config;

	private final JScrollPane scrollableContainer;

	// Shown in place of the table when there are no clues to list
	private final JTextArea emptyListMessage = JGenerator.makeJTextArea();

	private final JPanel allDropdownSections = new JPanel();

	private static final ImageIcon RESET_ICON;
	private static final ImageIcon RESET_HOVER_ICON;
	private static final ImageIcon COPY_ICON;
	private static final ImageIcon COPY_HOVER_ICON;
	private static final ImageIcon PASTE_ICON;
	private static final ImageIcon PASTE_HOVER_ICON;
	private static final ImageIcon EDIT_ICON;
	private static final ImageIcon EDIT_HOVER_ICON;

	private final JLabel resetMarkers = new JLabel(RESET_ICON);
	private final JLabel copyMarkers = new JLabel(COPY_ICON);
	private final JLabel pasteMarkers = new JLabel(PASTE_ICON);
	private final JLabel editMarkers = new JLabel(EDIT_ICON);

	static
	{
		final BufferedImage resetIcon = ImageUtil.loadImageResource(ClueDetailsPlugin.class, "/reset_icon.png");
		RESET_ICON = new ImageIcon(resetIcon);
		RESET_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(resetIcon, 0.53f));

		final BufferedImage copyIcon = ImageUtil.loadImageResource(ClueDetailsPlugin.class, "/copy_icon.png");
		COPY_ICON = new ImageIcon(copyIcon);
		COPY_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(copyIcon, 0.53f));

		final BufferedImage pasteIcon = ImageUtil.loadImageResource(ClueDetailsPlugin.class, "/paste_icon.png");
		PASTE_ICON = new ImageIcon(pasteIcon);
		PASTE_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(pasteIcon, 0.53f));

		final BufferedImage editIcon = ImageUtil.loadImageResource(ClueDetailsPlugin.class, "/edit_icon.png");
		EDIT_ICON = new ImageIcon(editIcon);
		EDIT_HOVER_ICON = new ImageIcon(ImageUtil.alphaOffset(editIcon, 0.53f));
	}

	private final JLabel statusLabel;
	private Timer statusLabelTimer;

	public ClueDetailsParentPanel(ConfigManager configManager, Gson gson, CluePreferenceManager cluePreferenceManager, ClueDetailsConfig config,
								  ClueDetailsSharingManager clueDetailsSharingManager, ClueDetailsPlugin plugin)
	{
		super(false);

		this.configManager = configManager;
		this.gson = gson;
		this.cluePreferenceManager = cluePreferenceManager;
		this.config = config;
		this.clueDetailsSharingManager = clueDetailsSharingManager;
		this.plugin = plugin;

		setBackground(ColorScheme.DARK_GRAY_COLOR);
		setLayout(new BorderLayout());

		setupTable();

		/* Setup overview panel */
		JPanel titlePanel = setupTitlePanel();

		titlePanel.add(setupImportExportButtons(), BorderLayout.EAST);

		statusLabel = new JLabel("", SwingConstants.CENTER);
		statusLabel.setVisible(false);
		statusLabel.setOpaque(false);
		statusLabel.setFocusable(false);
		statusLabel.setBackground(null);
		statusLabel.setBorder(new EmptyBorder(0, 0, 0, 0));
		titlePanel.add(statusLabel, BorderLayout.SOUTH);

		setupSearchBar();

		showMatchingClues("");

		// Filters
		setupFilters();

		emptyListMessage.setBorder(new EmptyBorder(10, 10, 10, 10));
		scrollableContainer = new JScrollPane(clueTable);
		scrollableContainer.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

		JPanel introDetailsPanel = new JPanel();
		introDetailsPanel.setLayout(new BorderLayout());
		introDetailsPanel.add(titlePanel, BorderLayout.NORTH);
		introDetailsPanel.add(searchCluesPanel, BorderLayout.CENTER);

		add(introDetailsPanel, BorderLayout.NORTH);
		add(scrollableContainer, BorderLayout.CENTER);

		refresh();
	}

	private void setupTable()
	{
		clueTableModel = new ClueTableModel();
		clueTable = new ClueJTable(clueTableModel);

		clueTable.setDefaultRenderer(Object.class, new ClueTableCellRenderer(this, cluePreferenceManager, configManager));
		clueTable.setDefaultEditor(Object.class, new ClueTableCellEditor(configManager, clueTable));

		JPopupMenu clueTablePopupMenu = getClueTablePopupMenu();
		clueTable.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				int row = clueTable.rowAtPoint(e.getPoint());
				int column = clueTable.columnAtPoint(e.getPoint());
				if (row < 0 || column < 0) return;

				ListItem item = (ListItem) clueTableModel.getValueAt(row, column);
				if (item.isHeader()) return;

				Clues clue = item.getClue();
				if (!clickedOnTextBox(e, row)) return;

				if (SwingUtilities.isLeftMouseButton(e))
				{
					boolean currentState = cluePreferenceManager.getHighlightPreference(clue.getClueID());
					boolean newState = !currentState;
					cluePreferenceManager.saveHighlightPreference(clue.getClueID(), newState);
					clueTable.repaint();
				}
				else if (SwingUtilities.isRightMouseButton(e))
				{
					rightClickedRow = row;
					clueTablePopupMenu.show(clueTable, e.getX(), e.getY());
				}
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				if (hoveredRow != -1)
				{
					int previousHoveredRow = hoveredRow;
					hoveredRow = -1;
					clueTable.repaint(clueTable.getCellRect(previousHoveredRow, 0, true));
				}
			}
		});
		clueTable.addMouseMotionListener(new MouseMotionAdapter()
		{
			@Override
			public void mouseMoved(MouseEvent e)
			{
				int row = clueTable.rowAtPoint(e.getPoint());

				if (row != hoveredRow)
				{
					int previousHoveredRow = hoveredRow;
					hoveredRow = row;

					if (previousHoveredRow != -1)
					{
						clueTable.repaint(clueTable.getCellRect(previousHoveredRow, 0, true));
					}
					if (hoveredRow != -1)
					{
						clueTable.repaint(clueTable.getCellRect(hoveredRow, 0, true));
					}
				}
			}
		});
	}

	private boolean clickedOnTextBox(MouseEvent e, int row)
	{
		Rectangle cellRect = clueTable.getCellRect(row, 0, false);

		int cellX = e.getX() - cellRect.x;
		int cellY = e.getY() - cellRect.y;

		Insets cellInsets = new Insets(5, 5, 0, 5);

		int textAreaX = cellInsets.left;
		int textAreaY = cellInsets.top;
		int textAreaWidth = cellRect.width - cellInsets.left - cellInsets.right;
		int textAreaHeight = cellRect.height - cellInsets.top - cellInsets.bottom;

		return cellX >= textAreaX && cellX <= textAreaX + textAreaWidth &&
			cellY >= textAreaY && cellY <= textAreaY + textAreaHeight;
	}

	private JPopupMenu getClueTablePopupMenu()
	{
		JPopupMenu popupMenu = new JPopupMenu();

		JMenuItem inputTextItem = new JMenuItem("Edit text");
		inputTextItem.addActionListener(event ->
		{
			clueTableModel.setEditableRow(rightClickedRow);
			clueTable.editCellAt(rightClickedRow, 0);
			Component editorComponent = clueTable.getEditorComponent();
			if (editorComponent != null)
			{
				editorComponent.requestFocusInWindow();
			}
		});
		popupMenu.add(inputTextItem);

		JMenuItem inputColorItem = new PopupMenuItem("Edit color");
		inputColorItem.addActionListener(event ->
		{
			ListItem item = (ListItem) clueTableModel.getValueAt(rightClickedRow, 0);
			Clues clue = item.getClue();
			int clueClueID = clue.getClueID();

			RuneliteColorPicker colorPicker = getColorPicker(clue.getDetailColor(configManager));
			colorPicker.setOnColorChange(c -> clueDetailsSharingManager.setClueColour(c, clueClueID));
			colorPicker.setVisible(true);
		});
		popupMenu.add(inputColorItem);

		JMenuItem addItems = new PopupMenuItem("Add items");
		addItems.addActionListener(event ->
		{
			Clues affectedClue = ((ListItem) clueTableModel.getValueAt(rightClickedRow, 0)).getClue();
			ItemPickerDialog itemPicker = getItemPicker("Select items to add");
			itemPicker.setOnConfirm(addedItems ->
			{
				Color clueColour = affectedClue.getDetailColor(configManager);
				String clueColourString = String.format("#%02X%02X%02X", clueColour.getRed(), clueColour.getGreen(), clueColour.getBlue());
				String message = String.format(
					"<html>Add the following items to <font color=%s>%s</font>?</html>",
					clueColourString,
					affectedClue.getDetail(configManager)
				);
				int confirm = showItemTableConfirmDialog(
					addedItems,
					"Confirm item addition",
					message
				);
				if (confirm == 0)
				{
					for (ItemDetails item : addedItems)
					{
						addItemToClue(item.getId(), affectedClue);
					}
				}
			});
			itemPicker.setVisible(true);
		});
		popupMenu.add(addItems);

		JMenuItem removeItems = new PopupMenuItem("Remove items");
		removeItems.addActionListener(event ->
		{
			Clues affectedClue = ((ListItem) clueTableModel.getValueAt(rightClickedRow, 0)).getClue();
			Set<Integer> affectedClueItems = new HashSet<>(affectedClue.getItems(plugin, configManager));
			List<ItemDetails> removableItems = plugin.getAllItems().stream()
				.filter(item -> affectedClueItems.contains(item.getId()))
				.collect(Collectors.toList());

			ItemPickerDialog itemPicker = getItemPicker("Select items to remove", removableItems);
			itemPicker.setOnConfirm(removedItems ->
			{
				Color clueColour = affectedClue.getDetailColor(configManager);
				String clueColourString = String.format("#%02X%02X%02X", clueColour.getRed(), clueColour.getGreen(), clueColour.getBlue());
				String message = String.format(
					"<html>Remove the following items from <font color=%s>%s</font>?</html>",
					clueColourString,
					affectedClue.getDetail(configManager)
				);
				int confirm = showItemTableConfirmDialog(
					removedItems,
					"Confirm item removal",
					message
				);
				if (confirm == 0)
				{
					for (ItemDetails item : removedItems)
					{
						removeItemFromClue(item.getId(), affectedClue);
					}
				}
			});
			itemPicker.setVisible(true);
		});
		popupMenu.add(removeItems);

		JMenuItem resetMenu = new PopupMenuItem("Reset details");
		resetMenu.addActionListener(event ->
		{
			DetailSelection selection = openDetailTypePopup("Choose details to reset", false);
			if (selection == null) return;

			ListItem item = (ListItem) clueTableModel.getValueAt(rightClickedRow, 0);
			int id = item.getClue().getClueID();
			openResetPopup(id, selection.isText(), selection.isColors(), selection.isItems(), selection.isWidgets());
		});
		popupMenu.add(resetMenu);

		JMenuItem copyClueDetail = new JMenuItem("Export to clipboard");
		copyClueDetail.addActionListener(event ->
		{
			ListItem item = (ListItem) clueTableModel.getValueAt(rightClickedRow, 0);
			ClueIdToDetails clueDetail = ClueIdToDetails.generateDetail(item.getClue().getClueID(), configManager, gson);
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(gson.toJson(clueDetail)), null);
			sendChatMessage("The clue detail was copied to your clipboard.");
		});
		popupMenu.add(copyClueDetail);

		return popupMenu;
	}

	@Value
	private static class DetailSelection
	{
		boolean text;
		boolean colors;
		boolean items;
		boolean widgets;
	}

	private DetailSelection openDetailTypePopup(String title, boolean selectedByDefault)
	{
		JCheckBox textBox = new JCheckBox("Text", selectedByDefault);
		JCheckBox colorBox = new JCheckBox("Color", selectedByDefault);
		JCheckBox itemsBox = new JCheckBox("Items", selectedByDefault);
		JCheckBox widgetsBox = new JCheckBox("Widgets", selectedByDefault);
		JCheckBox[] checkBoxes = {
			textBox, colorBox, itemsBox, widgetsBox
		};
		int confirm = JOptionPane.showConfirmDialog(
			this,
			checkBoxes,
			title,
			JOptionPane.OK_CANCEL_OPTION,
			JOptionPane.PLAIN_MESSAGE
		);

		if (confirm != 0) return null;

		DetailSelection selection = new DetailSelection(
			textBox.isSelected(), colorBox.isSelected(), itemsBox.isSelected(), widgetsBox.isSelected());

		boolean anySelected = selection.isText() || selection.isColors() || selection.isItems() || selection.isWidgets();
		return anySelected ? selection : null;
	}

	private void openResetPopup(boolean resetText, boolean resetColors, boolean resetItems, boolean resetWidgets)
	{
		StringBuilder messageBuilder = new StringBuilder("Are you sure you want to reset the following customised details for the currently filtered clues?");
		if (resetText) messageBuilder.append("\n - Text");
		if (resetColors) messageBuilder.append("\n - Colors");
		if (resetItems) messageBuilder.append("\n - Items");
		if (resetWidgets) messageBuilder.append("\n - Widgets");

		String confirmMessage = messageBuilder.toString();

		int confirm = JOptionPane.showConfirmDialog(ClueDetailsParentPanel.this,
			confirmMessage,
			"Warning", JOptionPane.OK_CANCEL_OPTION);

		if (confirm == 0)
		{
			clueDetailsSharingManager.resetClueDetails(resetText, resetColors, resetItems, resetWidgets);
		}
	}

	private void openResetPopup(int id, boolean resetText, boolean resetColors, boolean resetItems, boolean resetWidgets)
	{
		StringBuilder messageBuilder = new StringBuilder("Are you sure you want to reset the following details for this clue?");
		if (resetText) messageBuilder.append("\n - Text");
		if (resetColors) messageBuilder.append("\n - Colors");
		if (resetItems) messageBuilder.append("\n - Items");
		if (resetWidgets) messageBuilder.append("\n - Widgets");

		String confirmMessage = messageBuilder.toString();

		int confirm = JOptionPane.showConfirmDialog(ClueDetailsParentPanel.this,
			confirmMessage,
			"Warning", JOptionPane.OK_CANCEL_OPTION);

		if (confirm == 0)
		{
			clueDetailsSharingManager.resetClueDetail(id, resetText, resetColors, resetItems, resetWidgets);
		}
	}

	private JPanel setupTitlePanel()
	{
		JPanel titlePanel = new JPanel();
		titlePanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		titlePanel.setLayout(new BorderLayout());

		JTextArea title = JGenerator.makeJTextArea("Clue Details");
		title.setForeground(Color.WHITE);
		titlePanel.add(title, BorderLayout.WEST);

		return titlePanel;
	}
	private void setupSearchBar()
	{
		/* Search bar */
		searchBar.setIcon(IconTextField.Icon.SEARCH);
		searchBar.setPreferredSize(new Dimension(PluginPanel.PANEL_WIDTH - 20, 30));
		searchBar.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		searchBar.setHoverBackgroundColor(ColorScheme.DARK_GRAY_HOVER_COLOR);
		searchBar.getDocument().addDocumentListener(new DocumentListener()
		{
			@Override
			public void insertUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}

			@Override
			public void removeUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}

			@Override
			public void changedUpdate(DocumentEvent e)
			{
				onSearchBarChanged();
			}
		});

		searchCluesPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
		searchCluesPanel.setLayout(new BorderLayout(0, BORDER_OFFSET));
		searchCluesPanel.add(searchBar, BorderLayout.CENTER);
	}

	private JPanel setupImportExportButtons()
	{
		// Import/Export Options
		JPanel markerButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 3));

		resetMarkers.setToolTipText("Reset details for currently filtered clues");
		resetMarkers.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					DetailSelection selection = openDetailTypePopup("Choose details to reset", false);
					if (selection == null) return;

					openResetPopup(selection.isText(), selection.isColors(), selection.isItems(), selection.isWidgets());
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				resetMarkers.setIcon(RESET_HOVER_ICON);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				resetMarkers.setIcon(RESET_ICON);
			}
		});

		copyMarkers.setToolTipText("Export details for currently filtered clues to your clipboard");
		copyMarkers.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					DetailSelection selection = openDetailTypePopup("Choose details to export", true);
					if (selection == null) return;

					clueDetailsSharingManager.exportClueDetails(selection.isText(), selection.isColors(), selection.isItems(), selection.isWidgets());
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				copyMarkers.setIcon(COPY_HOVER_ICON);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				copyMarkers.setIcon(COPY_ICON);
			}
		});

		pasteMarkers.setToolTipText("Import details from your clipboard");
		JPopupMenu importPopupMenu = getImportPopupMenu();
		pasteMarkers.setComponentPopupMenu(importPopupMenu);
		pasteMarkers.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					importPopupMenu.show(pasteMarkers, e.getX(), e.getY());
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				pasteMarkers.setIcon(PASTE_HOVER_ICON);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				pasteMarkers.setIcon(PASTE_ICON);
			}
		});

		editMarkers.setToolTipText("Edit details for currently filtered clues");
		JPopupMenu editPopupMenu = getEditPopupMenu();
		editMarkers.setComponentPopupMenu(editPopupMenu);
		editMarkers.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent e)
			{
				if (SwingUtilities.isLeftMouseButton(e))
				{
					editPopupMenu.show(editMarkers, e.getX(), e.getY());
				}
			}

			@Override
			public void mouseEntered(MouseEvent e)
			{
				editMarkers.setIcon(EDIT_HOVER_ICON);
			}

			@Override
			public void mouseExited(MouseEvent e)
			{
				editMarkers.setIcon(EDIT_ICON);
			}
		});

		markerButtons.add(editMarkers);
		markerButtons.add(resetMarkers);
		markerButtons.add(pasteMarkers);
		markerButtons.add(copyMarkers);

		return markerButtons;
	}

	private void setupFilters()
	{
		tierFilterDropdown = makeNewDropdown(ClueDetailsConfig.ClueTierFilter.displayFilters(), "filterListByTier");
		JPanel filtersTierPanel = makeDropdownPanel(tierFilterDropdown, "Tier");
		filtersTierPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		regionFilterDropdown = makeNewDropdown(ClueDetailsConfig.ClueRegionFilter.displayFilters(), "filterListByRegion");
		JPanel filtersRegionPanel = makeDropdownPanel(regionFilterDropdown, "Region");
		filtersRegionPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		orderDropdown = makeNewDropdown(ClueDetailsConfig.ClueOrdering.values(), "orderListBy");
		JPanel orderPanel = makeDropdownPanel(orderDropdown, "Ordering");
		orderPanel.setPreferredSize(new Dimension(PANEL_WIDTH, DROPDOWN_HEIGHT));

		allDropdownSections.setLayout(new BoxLayout(allDropdownSections, BoxLayout.Y_AXIS));
		allDropdownSections.setBorder(new EmptyBorder(0, 0, 10, 0));
		allDropdownSections.add(filtersTierPanel);
		allDropdownSections.add(filtersRegionPanel);
		allDropdownSections.add(orderPanel);

		searchCluesPanel.add(allDropdownSections, BorderLayout.NORTH);
	}

	private JPopupMenu getImportPopupMenu()
	{
		JPopupMenu popupMenu = createTitledPopupMenu("Import details from your clipboard");

		JMenuItem importAll = new JMenuItem("Import all");
		importAll.addActionListener(event ->
			clueDetailsSharingManager.promptForImport(false)
		);
		popupMenu.add(importAll);

		JMenuItem importFiltered = new JMenuItem("Import for currently filtered clues only");
		importFiltered.addActionListener(event ->
			clueDetailsSharingManager.promptForImport(true)
		);
		popupMenu.add(importFiltered);

		return popupMenu;
	}

	private JPopupMenu getEditPopupMenu()
	{
		JPopupMenu popupMenu = createTitledPopupMenu("Edit filtered details");

		JMenuItem literalTextReplace = new PopupMenuItem("Replace text");
		literalTextReplace.addActionListener(event ->
			showLiteralReplacePopup()
		);
		popupMenu.add(literalTextReplace);

		JMenuItem setColourForClues = new PopupMenuItem("Set color");
		setColourForClues.addActionListener(event ->
		{
			RuneliteColorPicker colorPicker = getColorPicker(Color.WHITE);
			// Only set colour on close because my god that was a lot of config updates per frame
			colorPicker.setOnClose(c ->
			{
				List<Clues> affectedClues = getVisibleClues();
				if (showColourChangeConfirmDialog(null, c, affectedClues.size()) == 0)
				{
					for (Clues clue : affectedClues) clueDetailsSharingManager.setClueColour(c, clue.getClueID());
				}
			});
			colorPicker.setVisible(true);
		});
		popupMenu.add(setColourForClues);

		JMenuItem replaceColourForClues = new PopupMenuItem("Replace color");
		replaceColourForClues.addActionListener(event ->
		{
			List<Clues> visibleClues = getVisibleClues();
			Set<Color> visibleColours = new HashSet<>();
			visibleClues.forEach(c -> visibleColours.add(c.getDetailColor(configManager)));
			if (visibleColours.isEmpty())
			{
				JOptionPane.showMessageDialog(this, "No clues match the current filter.", "Replace color", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			Color[] colours = visibleColours.toArray(Color[]::new);

			JComboBox<Color> colourList = new JComboBox<>(colours);
			colourList.setRenderer(new ColourListCellRenderer());

			int confirm = JOptionPane.showConfirmDialog(
				this,
				colourList,
				"Select a color to replace",
				JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE
			);

			if (confirm == 0 && colourList.getSelectedItem() != null)
			{
				Color prevColour = (Color) colourList.getSelectedItem();
				List<Clues> affectedClues = visibleClues.stream().filter(clue ->
					clue.getDetailColor(configManager).getRGB() == prevColour.getRGB()).collect(Collectors.toList()
				);

				RuneliteColorPicker colorPicker = getColorPicker(prevColour);
				colorPicker.setOnClose(c ->
				{
					if (showColourChangeConfirmDialog(prevColour, c, affectedClues.size()) == 0)
					{
						for (Clues clue : affectedClues) clueDetailsSharingManager.setClueColour(c, clue.getClueID());
					}
				});
				colorPicker.setVisible(true);
			}
		});
		popupMenu.add(replaceColourForClues);

		// TODO: add/remove all items at once rather than one at a time
		JMenuItem addItemToClues = new PopupMenuItem("Add items");
		addItemToClues.addActionListener(event ->
		{
			// The picker is modeless, so apply to the clues filtered when it was opened
			List<Clues> visibleClues = getVisibleClues();
			ItemPickerDialog itemPicker = getItemPicker("Select items to add");
			itemPicker.setOnConfirm(selectedItems ->
			{
				int confirm = showItemTableConfirmDialog(
					selectedItems,
					"Confirm item addition",
					"Are you sure you want to add the following items to the currently filtered clues?"
				);
				if (confirm == 0)
				{
					for (Clues clue : visibleClues)
					{
						for (ItemDetails item : selectedItems)
						{
							addItemToClue(item.getId(), clue);
						}
					}
				}
			});
			itemPicker.setVisible(true);
		});
		popupMenu.add(addItemToClues);

		JMenuItem removeItemFromClues = new PopupMenuItem("Remove items");
		removeItemFromClues.addActionListener(event ->
		{
			List<Clues> visibleClues = getVisibleClues();
			Set<Integer> visibleClueItems = visibleClues.stream()
				.flatMap(clue -> clue.getItems(plugin, configManager).stream())
				.collect(Collectors.toSet());
			List<ItemDetails> removableItems = plugin.getAllItems().stream()
				.filter(item -> visibleClueItems.contains(item.getId()))
				.collect(Collectors.toList());
			ItemPickerDialog itemPicker = getItemPicker("Select items to remove", removableItems);
			itemPicker.setOnConfirm(selectedItems ->
			{
				int confirm = showItemTableConfirmDialog(
					selectedItems,
					"Confirm item removal",
					"Are you sure you want to remove the following items from the currently filtered clues?"
				);
				if (confirm == 0)
				{
					for (Clues clue : visibleClues)
					{
						for (ItemDetails item : selectedItems)
						{
							removeItemFromClue(item.getId(), clue);
						}
					}
				}
			});
			itemPicker.setVisible(true);
		});
		popupMenu.add(removeItemFromClues);

		JMenuItem replaceItemForClues = new PopupMenuItem("Replace item");
		replaceItemForClues.addActionListener(event ->
		{
			List<Clues> visibleClues = getVisibleClues();
			Set<Integer> visibleClueItems =
				visibleClues.stream()
					.flatMap(clue -> clue.getItems(plugin, configManager).stream())
					.collect(Collectors.toSet());
			List<ItemDetails> removableItems =
				plugin.getAllItems().stream()
					.filter(item -> visibleClueItems.contains(item.getId()))
					.collect(Collectors.toList());

			ItemPickerDialog removePicker = getItemPicker("Choose item to replace", removableItems, false);
			removePicker.setOnConfirm(removedItemList ->
			{
				int removedItemId = removedItemList.get(0).getId();
				List<Clues> affectedClues =
					visibleClues.stream()
						.filter(clue -> clue.getItems(plugin, configManager).contains(removedItemId))
						.collect(Collectors.toList());
				ItemPickerDialog addPicker = getItemPicker("Select new items");
				addPicker.setOnConfirm(addedItems ->
				{
					if (showReplaceItemConfirmDialog(removedItemList, addedItems, affectedClues.size()) == 0)
					{
						for (Clues clue : affectedClues)
						{
							removeItemFromClue(removedItemId, clue);
							for (ItemDetails addedItem : addedItems)
							{
								addItemToClue(addedItem.getId(), clue);
							}
						}
					}
				});
				addPicker.setVisible(true);
			});
			removePicker.setVisible(true);
		});
		popupMenu.add(replaceItemForClues);

		return popupMenu;
	}

	private JComboBox<Enum> makeNewDropdown(Enum[] values, String key)
	{
		JComboBox<Enum> dropdown = new JComboBox<>(values);
		dropdown.setFocusable(false);
		dropdown.setForeground(Color.WHITE);
		dropdown.setRenderer(new DropdownRenderer());
		dropdown.addItemListener(e ->
		{
			if (e.getStateChange() == ItemEvent.SELECTED)
			{
				Enum source = (Enum) e.getItem();
				configManager.setConfiguration(ClueDetailsConfig.class.getAnnotation(ConfigGroup.class).value(), key,
					source);
			}
		});

		return dropdown;
	}

	private JPanel makeDropdownPanel(JComboBox dropdown, String name)
	{
		// Filters
		JTextArea filterName = JGenerator.makeJTextArea(name);
		filterName.setForeground(Color.WHITE);

		JPanel filtersPanel = new JPanel();
		filtersPanel.setLayout(new BorderLayout());
		filtersPanel.setBorder(new EmptyBorder(0, 0, BORDER_OFFSET, 0));
		filtersPanel.setMinimumSize(new Dimension(PANEL_WIDTH, BORDER_OFFSET));
		filtersPanel.add(filterName, BorderLayout.CENTER);
		filtersPanel.add(dropdown, BorderLayout.EAST);

		return filtersPanel;
	}

	private void showMatchingClues(String searchText)
	{
		final String[] searchTerms = searchText.toLowerCase().split("\\s+");

		List<ListItem> filteredItems = new ArrayList<>();
		ListItem header = null;
		for (ListItem item : allClues)
		{
			if (item.isHeader())
			{
				header = item;
			}
			else
			{
				Clues clue = item.getClue();
				List<String> keywords = new ArrayList<>();
				keywords.add(clue.getDetail(configManager).toLowerCase());
				keywords.add(Integer.toString(clue.getClueID()));

				boolean matches = Arrays.stream(searchTerms)
					.allMatch(term -> keywords.stream().anyMatch(keyword -> keyword.contains(term)));

				if (matches)
				{
					// Only add header if search result contains items for that header
					if (header != null)
					{
						filteredItems.add(header);
						header = null;
					}
					filteredItems.add(item);
				}
			}
		}

		updateClueList(filteredItems);
		updateEmptyListMessage(filteredItems.isEmpty() ? getEmptyListReason(searchText) : null);
	}

	private String getEmptyListReason(String searchText)
	{
		StringBuilder reason = new StringBuilder("No clues match your current filters:");
		if (config.onlyShowMarkedClues())
		{
			reason.append("\n\n- \"Only show marked clues in the sidebar\" is on in the plugin settings");
		}
		if (!searchText.isBlank())
		{
			reason.append("\n\n- Search: ").append(searchText.trim());
		}
		if (config.filterListByTier() != ClueTierFilter.SHOW_ALL)
		{
			reason.append("\n\n- Tier: ").append(config.filterListByTier().getDisplayName());
		}
		if (config.filterListByRegion() != ClueRegionFilter.SHOW_ALL)
		{
			reason.append("\n\n- Region: ").append(config.filterListByRegion().getDisplayName());
		}
		return reason.toString();
	}

	private void updateEmptyListMessage(String message)
	{
		// The list is first built before the container exists, and before any clues have loaded
		if (scrollableContainer == null) return;

		emptyListMessage.setText(message);
		Component view = message == null ? clueTable : emptyListMessage;
		if (scrollableContainer.getViewport().getView() != view)
		{
			scrollableContainer.setViewportView(view);
		}
	}

	private void onSearchBarChanged()
	{
		final String text = searchBar.getText();
		showMatchingClues(text);
	}

	public void refresh()
	{
		SwingWorker<List<ListItem>, Void> worker = new SwingWorker<>()
		{
			@Override
			protected List<ListItem> doInBackground()
			{
				// Update dropdowns to match current config
				tierFilterDropdown.setSelectedItem(
					ClueTierFilter.valueOf(configManager.getConfiguration(GROUP, "filterListByTier")));
				regionFilterDropdown.setSelectedItem(
					ClueRegionFilter.valueOf(configManager.getConfiguration(GROUP, "filterListByRegion")));
				orderDropdown.setSelectedItem(
					ClueOrdering.valueOf(configManager.getConfiguration(GROUP, "orderListBy")));

				List<Clues> filteredClues = Clues.CLUES.stream()
					.filter(config.filterListByTier())
					.filter(config.filterListByRegion())
					.filter(ClueDetailsParentPanel.this::filterUnmarkedClues)
					.sorted(config.orderListBy())
					.collect(Collectors.toList());

				ClueFilter[] sections = config.orderListBy().getSections();

				List<ListItem> items = new ArrayList<>();

				for (ClueFilter section : sections)
				{
					List<Clues> filterList = filteredClues.stream()
						.filter(section)
						.collect(Collectors.toList());

					if (!filterList.isEmpty())
					{
						items.add(new ListItem(section.getDisplayName()));
						for (Clues clue : filterList)
						{
							items.add(new ListItem(clue));
						}
					}
				}
				return items;
			}

			@Override
			protected void done()
			{
				try
				{
					List<ListItem> items = get();
					allClues = items;
					String searchText = searchBar.getText() != null ? searchBar.getText() : "";
					showMatchingClues(searchText);
				}
				catch (InterruptedException | ExecutionException e)
				{
					log.error("Failed to refresh clue list", e);
				}
			}
		};
		worker.execute();
	}

	private void updateClueList(List<ListItem> items)
	{
		if (SwingUtilities.isEventDispatchThread())
		{
			clueTableModel.setItems(items);
		}
		else
		{
			SwingUtilities.invokeLater(() -> clueTableModel.setItems(items));
		}
	}

	public boolean filterUnmarkedClues(Clues clue)
	{
		if (!config.onlyShowMarkedClues()) return true;
		return cluePreferenceManager.getHighlightPreference(clue.getClueID());
	}

	private RuneliteColorPicker getColorPicker(Color color)
	{
		RuneliteColorPicker colorPicker = plugin.getColorPickerManager().create(
			SwingUtilities.windowForComponent(this),
			color,
			"Edit Clue Detail Color",
			true);
		colorPicker.setLocationRelativeTo(this);
		return colorPicker;
	}

	private ItemPickerDialog getItemPicker(String title, List<ItemDetails> items)
	{
		return getItemPicker(title, items, true);
	}

	private ItemPickerDialog getItemPicker(String title)
	{
		return getItemPicker(title, plugin.getAllItems());
	}

	private ItemPickerDialog getItemPicker(String title, List<ItemDetails> items, boolean allowMultiSelect)
	{
		ItemPickerDialog itemPicker = new ItemPickerDialog(
			SwingUtilities.windowForComponent(this),
			title,
			items,
			allowMultiSelect
		);
		itemPicker.setLocationRelativeTo(this);
		return itemPicker;
	}

	private void sendChatMessage(final String message)
	{
		plugin.getChatMessageManager().queue(QueuedMessage.builder()
			.type(ChatMessageType.CONSOLE)
			.runeLiteFormattedMessage(message)
			.build());
	}

	public void updateStatus(String newStatusText) {
		SwingUtilities.invokeLater(() -> {
			if (statusLabelTimer != null && statusLabelTimer.isRunning()) {
				statusLabelTimer.stop();
			}
			statusLabel.setText(newStatusText);
			statusLabel.setVisible(true);
			revalidate();
			repaint();
		});
	}

	public void updateStatusTemporarily(String newStatusText, int durationMS) {
		SwingUtilities.invokeLater(() -> {
			if (statusLabelTimer != null && statusLabelTimer.isRunning()) {
				statusLabelTimer.stop();
			}
			statusLabel.setText(newStatusText);
			statusLabel.setVisible(true);
			revalidate();
			repaint();

			statusLabelTimer = new Timer(durationMS, actionEvent -> {
				statusLabel.setVisible(false);
				revalidate();
				repaint();
			});
			statusLabelTimer.setRepeats(false);
			statusLabelTimer.start();
		});
	}

	public List<Clues> getVisibleClues()
	{
		return clueTableModel.getItems().stream()
			.filter(item -> !item.isHeader())
			.map(ListItem::getClue)
			.distinct()
			.collect(Collectors.toList());
	}

	private void showLiteralReplacePopup()
	{
		JTextField findField = new JTextField();
		JTextField replaceField = new JTextField();

		Object[] message = {
			"Replace:", findField,
			"With:", replaceField
		};

		final JOptionPane optionPane = new JOptionPane(
			message,
			JOptionPane.PLAIN_MESSAGE,
			JOptionPane.OK_CANCEL_OPTION
		);

		final JDialog dialog = new JDialog();
		dialog.setTitle("Replace");
		dialog.setModal(true);
		dialog.setContentPane(optionPane);
		optionPane.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, e ->
		{
			if (dialog.isVisible() && (e.getSource() == optionPane))
			{
				Object selectedValue = optionPane.getValue();
				if (!(selectedValue instanceof Integer))
				{
					return;
				}

				switch ((Integer) selectedValue)
				{
					case JOptionPane.ERROR:
						return;
					case JOptionPane.OK_OPTION:
						if (findField.getText().isEmpty())
						{
							JOptionPane.showMessageDialog(
								dialog,
								"Text to replace cannot be blank",
								"",
								JOptionPane.WARNING_MESSAGE
							);
							optionPane.setValue(JOptionPane.ERROR);
							return;
						}
					default:
						dialog.setVisible(false);
				}
			}
		});
		dialog.pack();
		dialog.setLocationRelativeTo(plugin.getPanel());
		dialog.setVisible(true);
		dialog.dispose();

		// Closing the dialog with its window button leaves no option selected
		Object confirm = optionPane.getValue();

		if (confirm instanceof Integer && (Integer) confirm == JOptionPane.OK_OPTION)
		{
			String findText = findField.getText();
			String replaceText = replaceField.getText();
			for (Clues clue : getVisibleClues())
			{
				String originalDetail = clue.getDetail(configManager);
				if (originalDetail.contains(findText))
				{
					String newDetail = originalDetail.replace(findText, replaceText);
					configManager.setConfiguration("clue-details-text", String.valueOf(clue.getClueID()), newDetail);
				}
			}
		}

		plugin.getPanel().refresh();
	}

	private void addItemToClue(Integer itemId, Clues clue)
	{
		int clueId = clue.getClueID();
		List<Integer> clueItemIds = cluePreferenceManager.getItemsPreference(clueId);

		if (clueItemIds == null)
		{
			clueItemIds = new ArrayList<>();
		}

		if (!clueItemIds.contains(itemId))
		{
			clueItemIds.add(itemId);
		}

		cluePreferenceManager.saveItemsPreference(clueId, clueItemIds);
	}

	private void removeItemFromClue(Integer itemId, Clues clue)
	{
		int clueId = clue.getClueID();
		List<Integer> clueItemIds = cluePreferenceManager.getItemsPreference(clueId);

		if (clueItemIds != null)
		{
			clueItemIds.remove(itemId);
		}
		else
		{
			clueItemIds = new ArrayList<>();
		}

		cluePreferenceManager.saveItemsPreference(clueId, clueItemIds);
	}

	private int showColourChangeConfirmDialog(Color oldColour, Color newColour, int affectedClueCount)
	{
		String oldColourString = oldColour == null ? "" : String.format("#%02X%02X%02X", oldColour.getRed(), oldColour.getGreen(), oldColour.getBlue());
		String oldColourMessage = oldColour == null ? "" : String.format("from <font color=%s>%s</font>", oldColourString, oldColourString);
		String newColourString = String.format("#%02X%02X%02X", newColour.getRed(), newColour.getGreen(), newColour.getBlue());
		String confirmMessage = String.format(
			"<html>Are you sure you want to change the color of %d clues %s to <font color=%s>%s</font>?</html>",
			affectedClueCount,
			oldColourMessage,
			newColourString,
			newColourString
		);
		return JOptionPane.showConfirmDialog(
			this,
			confirmMessage,
			"Confirm color change",
			JOptionPane.YES_NO_OPTION,
			JOptionPane.PLAIN_MESSAGE
		);
	}

	private int showItemTableConfirmDialog(List<ItemDetails> items, String title, String message)
	{
		JScrollPane scrollPane = getItemTableScrollPane(items, null);

		Object[] msg = {
			message,
			scrollPane
		};

		return JOptionPane.showConfirmDialog(
			this,
			msg,
			title,
			JOptionPane.YES_NO_OPTION,
			JOptionPane.PLAIN_MESSAGE
		);
	}

	private int showReplaceItemConfirmDialog(List<ItemDetails> removedItemList, List<ItemDetails> addedItems, int affectedClueCount)
	{
		JScrollPane removedItemScrollPane = getItemTableScrollPane(removedItemList, 1);
		JScrollPane addedItemScrollPane = getItemTableScrollPane(addedItems, null);

		Object[] msg = {
			"Replace:",
			removedItemScrollPane,
			String.format("With: (will affect %d clues)", affectedClueCount),
			addedItemScrollPane
		};

		return JOptionPane.showConfirmDialog(
			this,
			msg,
			"Confirm item replace",
			JOptionPane.YES_NO_OPTION,
			JOptionPane.PLAIN_MESSAGE
		);
	}

	private JScrollPane getItemTableScrollPane(List<ItemDetails> items, Integer overrideColumnCount)
	{
		int tableColumns = overrideColumnCount == null ? Math.min(items.size(), ItemTableModel.DEFAULT_COLUMN_COUNT): overrideColumnCount;
		ItemTableModel tableModel = new ItemTableModel(tableColumns);
		ItemPickerJTable itemTable = new ItemPickerJTable(tableModel, false, false);
		itemTable.setDefaultRenderer(Object.class, new ItemTableCellRenderer());
		tableModel.setItems(items);

		JScrollPane scrollPane = new JScrollPane(itemTable, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
		int tableHeight = tableModel.getRowCount() * itemTable.getRowHeight();
		int minPaneHeight = itemTable.getRowHeight();
		int maxPaneHeight = 3 * itemTable.getRowHeight();
		int paneHeight = Math.max(Math.min(tableHeight, maxPaneHeight), minPaneHeight);
		scrollPane.setPreferredSize(new Dimension((int) scrollPane.getPreferredSize().getWidth(), paneHeight));
		scrollPane.setBorder(new EmptyBorder(0, 0, 0, 0));

		return scrollPane;
	}

	// https://stackoverflow.com/a/79706033
	private JPopupMenu createTitledPopupMenu(String title)
	{
		JPopupMenu popupMenu = new JPopupMenu();
		Border titleUnderline = BorderFactory.createMatteBorder(1, 0, 0, 0, popupMenu.getForeground());
		TitledBorder labelBorder = BorderFactory.createTitledBorder(
				titleUnderline, title, TitledBorder.CENTER, TitledBorder.ABOVE_TOP
		);
		popupMenu.setBorder(BorderFactory.createCompoundBorder(popupMenu.getBorder(), labelBorder));

		// Prevent title cutoff, see: https://ateraimemo.com/en/Swing/PopupMenuWidth.html
		int width = getFontMetrics(getFont()).stringWidth(title) + popupMenu.getInsets().left + popupMenu.getInsets().right;
		popupMenu.add(Box.createHorizontalStrut(width));

		return popupMenu;
	}

	/**
	 * Menu item that opens a popup, shown with a right-aligned icon.
	 */
	private static class PopupMenuItem extends JMenuItem
	{
		private static final ImageIcon ICON = new ImageIcon(
			ImageUtil.recolorImage(
				ImageUtil.loadImageResource(ClueDetailsPlugin.class, "/popup_icon.png"),
				ColorScheme.LIGHT_GRAY_COLOR
			)
		);
		private static final int ICON_GAP = 1;

		public PopupMenuItem(String text)
		{
			super(text);
		}

		@Override
		public Dimension getPreferredSize()
		{
			Dimension size = super.getPreferredSize();
			size.width += ICON_GAP + ICON.getIconWidth();
			return size;
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			super.paintComponent(g);

			FontMetrics fm = getFontMetrics(getFont());
			int x = fm.stringWidth(getText()) + ICON_GAP;
			int y = (getHeight() - ICON.getIconHeight()) / 2;

			ICON.paintIcon(this, g, x, y);
		}
	}

	private static class ColourListCellRenderer extends JPanel implements ListCellRenderer<Color>
	{
		// I don't *think* I need to initialise this but better safe than sorry
		private Color swatchColour = Color.WHITE;

		private final static int SWATCH_PADDING = 1;
		private final static int SWATCH_WIDTH = 50;
		private final static int HEX_PAD = 5;

		public ColourListCellRenderer()
		{
			setOpaque(true);
		}

		@Override
		public Component getListCellRendererComponent(JList list, Color colour, int index, boolean isSelected, boolean cellHasFocus)
		{
			this.swatchColour = colour;
			if (isSelected) this.setBackground(ColorScheme.DARKER_GRAY_HOVER_COLOR);
			else this.setBackground(ColorScheme.DARKER_GRAY_COLOR);
			return this;
		}

		@Override
		public void paint(Graphics g)
		{
			super.paint(g);
			g.setColor(swatchColour);
			g.fillRect(SWATCH_PADDING, SWATCH_PADDING, SWATCH_WIDTH, this.getHeight() - SWATCH_PADDING * 2);
			String hex = String.format("#%02X%02X%02X", swatchColour.getRed(), swatchColour.getGreen(), swatchColour.getBlue());
			g.drawString(hex, SWATCH_PADDING + SWATCH_WIDTH + HEX_PAD, this.getHeight());
		}
	}

}
