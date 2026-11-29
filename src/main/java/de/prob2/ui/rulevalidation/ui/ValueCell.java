package de.prob2.ui.rulevalidation.ui;

import de.prob.animator.domainobjects.IdentifierNotInitialised;
import de.prob.model.brules.ComputationStatus;
import de.prob.model.brules.RuleResult;
import de.prob2.ui.internal.I18n;
import javafx.geometry.Pos;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableRow;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.util.Duration;

/**
 * @author Christoph Heinzen
 * @since 14.12.17
 */
public class ValueCell extends TreeTableCell<Object, Object> {

	private static final String STYLE_TRUE = "true", STYLE_FALSE = "false", STYLE_DISABLED = "rule-disabled";

	private final Tooltip tooltip;
	private final ContextMenu copyMenu;
	private boolean executable = true;

	ValueCell(I18n i18n) {
		setAlignment(Pos.CENTER_LEFT);
		tooltip = new Tooltip();
		tooltip.setShowDuration(Duration.INDEFINITE);
		MenuItem copyItem = new MenuItem(i18n.translate("rulevalidation.table.contextMenu.copyMessage"));
		copyItem.setOnAction(e -> handleCopyMessage());
		copyMenu = new ContextMenu(copyItem);
	}

	@Override
	protected void updateItem(Object item, boolean empty) {
		super.updateItem(item, empty);
		final TreeTableRow<Object> row = getTableRow();
		executable = !(row != null && row.getTreeItem() instanceof OperationItem opItem) || opItem.isExecutable();
		configureEmptyCell();
		if (!empty && item != null) {
			switch (item) {
				case RuleResult ruleResult ->
						configureForRuleResult(ruleResult);
				case RuleResult.CounterExample counterExample ->
						updateContentWithContextMenu(counterExample.getMessage());
				case RuleResult.SuccessMessage successMessage ->
						updateContentWithContextMenu(successMessage.getMessage());
				case ComputationStatus status ->
						configureForComputationResult(status);
				case IdentifierNotInitialised notInitialised ->
						updateContent(notInitialised.getResult());
				default ->
						updateContent(null);
			}
		}
	}

	private void configureForComputationResult(ComputationStatus result) {
		updateContent(result.toString());
		switch (result) {
			case EXECUTED -> getStyleClass().add(STYLE_TRUE);
			case DISABLED -> getStyleClass().add(STYLE_DISABLED);
			case NOT_EXECUTED -> {
				if (!executable) {
					// should not be translated? Appears next to rule states SUCCESS, FAIL, …
					updateContent("NOT EXECUTABLE");
				}
			}
		}
	}

	private void configureEmptyCell() {
		updateContent(null);
		getStyleClass().removeAll(STYLE_TRUE, STYLE_FALSE, STYLE_DISABLED);
		setContextMenu(null);
	}

	private void configureForRuleResult(RuleResult result) {
		updateContent(result.getRuleState().name());
		switch (result.getRuleState()) {
			case FAIL -> getStyleClass().add(STYLE_FALSE);
			case SUCCESS -> getStyleClass().add(STYLE_TRUE);
			case NOT_CHECKED -> {
				if (!executable) {
					updateContent("NOT CHECKABLE");
				}
			}
			case DISABLED -> getStyleClass().add(STYLE_DISABLED);
		}
	}

	private void updateContent(String content) {
		setText(content);
		if (content != null && !content.isEmpty()) {
			tooltip.setText(content);
			setTooltip(tooltip);
		} else {
			setTooltip(null);
		}
	}

	private void updateContentWithContextMenu(String message) {
		updateContent(message);
		setContextMenu(copyMenu);
	}

	private void handleCopyMessage() {
		final String text = getText();
		if (text == null) {
			return;
		}
		final ClipboardContent content = new ClipboardContent();
		content.putString(text);
		Clipboard.getSystemClipboard().setContent(content);
	}
}
