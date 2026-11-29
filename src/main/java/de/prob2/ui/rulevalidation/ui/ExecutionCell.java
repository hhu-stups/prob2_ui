package de.prob2.ui.rulevalidation.ui;

import de.be4.classicalb.core.parser.rules.AbstractOperation;
import de.prob2.ui.internal.I18n;
import de.prob2.ui.rulevalidation.RulesController;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.TreeTableCell;
import javafx.scene.control.TreeTableRow;

/**
 * @author Christoph Heinzen
 * @since 20.12.17
 */
public class ExecutionCell extends TreeTableCell<Object, Object> {

	private final Hyperlink executeLink;
	private String operationName;

	ExecutionCell(RulesController controller, I18n i18n) {
		setAlignment(Pos.CENTER_LEFT);
		executeLink = new Hyperlink(i18n.translate("common.buttons.execute"));
		executeLink.setPadding(new Insets(0));
		executeLink.setOnAction(event -> {
			executeLink.setVisited(false);
			if (operationName != null) {
				controller.executeOperation(operationName);
			}
		});
	}

	@Override
	protected void updateItem(Object item, boolean empty) {
		super.updateItem(item, empty);
		setText(null);
		final TreeTableRow<Object> row = getTableRow();
		if (!empty && row != null && row.getTreeItem() instanceof OperationItem operationItem
				&& operationItem.getValue() instanceof AbstractOperation operation && operationItem.isExecutable()) {
			operationName = operation.getName();
			setGraphic(executeLink);
		} else {
			operationName = null;
			setGraphic(null);
		}
	}
}
