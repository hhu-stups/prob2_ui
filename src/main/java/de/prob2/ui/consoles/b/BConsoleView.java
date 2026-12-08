package de.prob2.ui.consoles.b;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.google.inject.Inject;
import com.google.inject.Provider;
import com.google.inject.Singleton;

import de.prob.animator.domainobjects.DynamicCommandItem;
import de.prob.model.eventb.EventBModel;
import de.prob.model.representation.AbstractElement;
import de.prob.model.representation.AbstractModel;
import de.prob.model.representation.CSPModel;
import de.prob.model.representation.TLAModel;
import de.prob.model.representation.XTLModel;
import de.prob.statespace.Language;
import de.prob.statespace.Trace;
import de.prob2.ui.config.Config;
import de.prob2.ui.config.ConfigData;
import de.prob2.ui.config.ConfigListener;
import de.prob2.ui.consoles.ConsoleExecResultType;
import de.prob2.ui.dynamic.DynamicVisualizationStage;
import de.prob2.ui.helpsystem.HelpButton;
import de.prob2.ui.internal.FXMLInjected;
import de.prob2.ui.internal.I18n;
import de.prob2.ui.internal.StageManager;
import de.prob2.ui.internal.TranslatableAdapter;
import de.prob2.ui.internal.executor.CliTaskExecutor;
import de.prob2.ui.internal.executor.FxThreadExecutor;
import de.prob2.ui.prob2fx.CurrentTrace;
import de.prob2.ui.states.FullValueStage;

import javafx.beans.binding.Bindings;
import javafx.beans.binding.DoubleBinding;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuButton;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.Tooltip;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Region;

import org.fxmisc.richtext.CodeArea;
import org.fxmisc.wellbehaved.event.EventPattern;
import org.fxmisc.wellbehaved.event.InputMap;
import org.fxmisc.wellbehaved.event.Nodes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@FXMLInjected
@Singleton
public final class BConsoleView extends BorderPane {
	private static final Logger LOGGER = LoggerFactory.getLogger(BConsoleView.class);

	private static final double MAX_INPUT_HEIGHT_RATIO = 0.4;
	private static final double MAX_RESIZED_INPUT_HEIGHT_RATIO = 0.8;
	private static final double HISTORY_HEIGHT_RATIO = 0.35;
	private static final double INPUT_HEIGHT_BUFFER = 4.0;
	private static final double HISTORY_LIST_HEIGHT_BUFFER = 1.0;

	private final I18n i18n;
	private final FxThreadExecutor fxExecutor;
	private final CliTaskExecutor cliExecutor;
	private final CurrentTrace currentTrace;
	private final Provider<DynamicVisualizationStage> visualizationStageProvider;
	private final ObservableList<String> history; // previously executed inputs, oldest first (the most recent input is at the bottom)

	@FXML
	private Region inputContainer;
	@FXML
	private Region inputResizeHandle;
	@FXML
	private CodeArea consoleHistory;
	@FXML
	private BConsoleInput consoleInput;
	@FXML
	private CheckBox prettifyCheckBox;
	@FXML
	private ToggleButton historyToggle;
	@FXML
	private Region historyPane;
	@FXML
	private TextField historySearch;
	@FXML
	private ListView<String> historyList;
	@FXML
	private MenuButton visualizeButton;
	@FXML
	private ComboBox<Language> languageDropdown;
	@FXML
	private Label promptLabel;
	@FXML
	private HelpButton helpButton;

	private String savedText;
	private int historyPos;
	private final DoubleProperty resizedInputHeight = new SimpleDoubleProperty(this, "resizedInputHeight", 0.0);
	private double resizeStartY;
	private double resizeStartHeight;

	@Inject
	private BConsoleView(StageManager stageManager, I18n i18n, CurrentTrace currentTrace, Config config,
	                     FxThreadExecutor fxExecutor, CliTaskExecutor cliExecutor,
	                     Provider<DynamicVisualizationStage> visualizationStageProvider) {
		super();
		this.i18n = i18n;
		this.currentTrace = currentTrace;
		this.fxExecutor = fxExecutor;
		this.cliExecutor = cliExecutor;
		this.visualizationStageProvider = visualizationStageProvider;
		this.history = FXCollections.observableArrayList();

		this.savedText = "";
		this.historyPos = -1;

		config.addListener(new ConfigListener() {
			@Override
			public void loadConfig(ConfigData configData) {
				if (configData.bConsoleInstructions != null) {
					BConsoleView.this.history.setAll(configData.bConsoleInstructions);
				}
			}

			@Override
			public void saveConfig(ConfigData configData) {
				configData.bConsoleInstructions = new ArrayList<>(BConsoleView.this.history);
			}
		});
		stageManager.loadFXML(this, "b_console_view.fxml");
	}

	@FXML
	private void initialize() {
		this.languageDropdown.setConverter(this.i18n.translateConverter(TranslatableAdapter.adapter(l -> switch (l) {
			case CLASSICAL_B -> "consoles.b.toolbar.language.classicalB";
			case EVENT_B -> "consoles.b.toolbar.language.eventB";
			case TLA -> "consoles.b.toolbar.language.tla";
			case CSP -> "consoles.b.toolbar.language.csp";
			case XTL -> "consoles.b.toolbar.language.xtl";
			default -> throw new IllegalArgumentException("Unsupported language " + l);
		})));
		var prompt = this.languageDropdown.getSelectionModel().selectedItemProperty()
				             .map(l -> switch (l) {
					             case CLASSICAL_B -> "consoles.b.prompt.classicalB";
					             case EVENT_B -> "consoles.b.prompt.eventB";
					             case TLA -> "consoles.b.prompt.tla";
					             case CSP -> "consoles.b.prompt.csp";
					             case XTL -> "consoles.b.prompt.xtl";
					             default -> throw new IllegalArgumentException("Unsupported language " + l);
				             })
				             .orElse("consoles.b.prompt.classicalB");
		this.promptLabel.textProperty().bind(this.i18n.translateBinding(prompt));
		this.languageDropdown.getSelectionModel().selectedItemProperty()
				.map(Language.CLASSICAL_B::equals)
				.orElse(true)
				.subscribe(this.consoleInput.getBInterpreter()::setBMode);

		this.currentTrace.stateSpaceProperty().subscribe(ss -> {
			Language selectedItem = this.languageDropdown.getSelectionModel().getSelectedItem();

			List<Language> languages;
			if (ss == null) {
				languages = List.of(Language.CLASSICAL_B);
			} else {
				AbstractModel model = ss.getModel();
				languages = switch (model) {
					case EventBModel eventBModel -> List.of(Language.EVENT_B, Language.CLASSICAL_B);
					case CSPModel cspModel -> List.of(Language.CSP);
					case TLAModel tlaModel -> List.of(Language.TLA, Language.CLASSICAL_B);
					case XTLModel xtlModel -> List.of(Language.XTL);
					case null, default -> List.of(Language.CLASSICAL_B);
				};

				if (model != null) {
					String name;
					AbstractElement mainComponent = model.getMainComponent();
					if (mainComponent != null) {
						name = mainComponent.toString();
					} else {
						File modelFile = model.getModelFile();
						if (modelFile != null) {
							name = modelFile.getName();
						} else {
							name = this.i18n.translate("common.notAvailable");
						}
					}
					this.appendHistoryWithoutDuplicates(this.i18n.translate("consoles.b.message.modelLoaded", name), Set.of("console", "message"));
				}
			}
			this.languageDropdown.getItems().setAll(languages);

			if (this.languageDropdown.getItems().contains(selectedItem)) {
				this.languageDropdown.getSelectionModel().select(selectedItem);
			} else {
				this.languageDropdown.getSelectionModel().selectFirst();
			}
		});
		this.handleClear();

		this.helpButton.setHelpContent("mainView.bconsole", null);

		this.consoleHistory.getStyleClass().add("console");
		this.consoleHistory.setUndoManager(null);
		this.initializeHistoryContextMenu();
		this.consoleHistory.setEditable(false);
		this.consoleHistory.setWrapText(true);
		Nodes.addInputMap(this.consoleHistory, InputMap.consume(EventPattern.keyTyped(), e -> {
			this.consoleInput.requestFocus();
			this.consoleInput.fireEvent(e);
		}));
		Nodes.addInputMap(this.consoleInput, InputMap.consume(EventPattern.keyPressed(KeyCode.ENTER, KeyCombination.SHIFT_DOWN), e -> this.consoleInput.insertText(this.consoleInput.getCaretPosition(), "\n")));
		Nodes.addInputMap(this.consoleInput, InputMap.consume(EventPattern.keyPressed(KeyCode.ENTER), e -> this.trigger()));

		// history with arrow keys
		Nodes.addInputMap(this.consoleInput, InputMap.consumeWhen(EventPattern.keyPressed(KeyCode.UP), () -> this.consoleInput.getCurrentParagraph() <= 0, e -> gotoPrevious()));
		Nodes.addInputMap(this.consoleInput, InputMap.consumeWhen(EventPattern.keyPressed(KeyCode.DOWN), () -> this.consoleInput.getCurrentParagraph() >= this.consoleInput.getParagraphs().size() - 1, e -> gotoNext()));

		this.initializeHistoryPane();
		this.initializeInputBar();
	}

	private void initializeHistoryPane() {
		this.historyPane.visibleProperty().bind(this.historyToggle.selectedProperty());
		this.historyPane.managedProperty().bind(this.historyPane.visibleProperty());
		this.historyPane.prefHeightProperty().bind(this.heightProperty().multiply(HISTORY_HEIGHT_RATIO));
		this.historyToggle.setOnAction(e -> {
			if (this.historyToggle.isSelected()) {
				this.historySearch.requestFocus();
			}
		});

		FilteredList<String> filteredHistory = new FilteredList<>(this.history);
		filteredHistory.predicateProperty().bind(this.historySearch.textProperty().map(searchText -> historyEntry -> historyEntry.toLowerCase(Locale.ROOT).contains(searchText.toLowerCase(Locale.ROOT))));
		this.historyList.setItems(filteredHistory);
		this.historyList.setCellFactory(list -> new HistoryCell());

		this.historyList.getItems().addListener((ListChangeListener<String>) c -> this.scrollHistoryToBottom());
		this.historyPane.visibleProperty().subscribe(this::scrollHistoryToBottom);

		// single click: put entry into the input and keep browsing the list with the arrow keys,
		// double click: execute it right away
		this.historyList.setOnMouseClicked(e -> {
			int selected = this.historyList.getSelectionModel().getSelectedIndex();
			String selectedItem = this.historyList.getItems().get(selected);
			if (e.getButton() == MouseButton.PRIMARY && selectedItem != null) {
				this.setInput(selectedItem);
				this.setHistoryPos(selected);
				if (e.getClickCount() == 2) {
					this.trigger();
				}
			}
		});
		Nodes.addInputMap(this.historyList, InputMap.sequence(
				InputMap.consume(EventPattern.keyPressed(KeyCode.ENTER), e -> this.executeSelectedHistoryEntry()),
				InputMap.consume(EventPattern.keyPressed(KeyCode.DELETE), e -> this.history.remove(this.historyList.getSelectionModel().getSelectedItem())),
				InputMap.consume(EventPattern.keyPressed(KeyCode.UP), e -> gotoPrevious()),
				InputMap.consume(EventPattern.keyPressed(KeyCode.DOWN), e -> gotoNext())
		));
		Nodes.addInputMap(this.historySearch, InputMap.sequence(
				InputMap.consume(EventPattern.keyPressed(KeyCode.UP), e -> {
					this.historyList.requestFocus();
					this.gotoPrevious();
				}),
				InputMap.consume(EventPattern.keyPressed(KeyCode.ENTER), e -> {
					this.gotoPrevious();
					this.executeSelectedHistoryEntry();
				})
		));
		// ESC anywhere in the console (e.g. in the input or the list) closes the history
		Nodes.addInputMap(this, InputMap.consumeWhen(EventPattern.keyPressed(KeyCode.ESCAPE), this.historyToggle::isSelected, e -> this.closeHistory()));
		Nodes.addInputMap(this, InputMap.consume(EventPattern.keyPressed(KeyCode.F, KeyCombination.SHORTCUT_DOWN), e -> this.searchHistory()));
	}

	private void gotoPrevious() {
		this.setHistoryPos(this.historyPos == -1 ? this.historyList.getItems().size() - 1 : Math.max(0, this.historyPos - 1));
		if (this.historyPos != -1) {
			this.historyToggle.setSelected(true);
		}
		this.consoleInput.requestFocus();
	}

	private void gotoNext() {
		if (this.historyPos != -1 && this.historyPos + 1 < this.historyList.getItems().size()) {
			this.setHistoryPos(this.historyPos + 1);
		} else {
			this.setHistoryPos(-1);
			this.historyToggle.setSelected(false);
		}
		this.consoleInput.requestFocus();
	}

	private void searchHistory() {
		String selection = (this.consoleInput.isFocused() ? this.consoleInput : this.consoleHistory).getSelectedText().strip();
		this.historyToggle.setSelected(true);
		if (!selection.isEmpty()) {
			this.historySearch.setText(selection);
		}
		this.historySearch.requestFocus();
		this.historySearch.selectAll();
	}

	private void scrollHistoryToBottom() {
		if (this.historyPos == -1 && !this.historyList.getItems().isEmpty()) {
			this.historyList.scrollTo(this.historyList.getItems().size());
		}
	}

	private void closeHistory() {
		this.historyToggle.setSelected(false);
		this.setHistoryPos(this.historyList.getItems().size() - 1);
		this.consoleInput.requestFocus();
	}

	private void initializeInputBar() {
		this.consoleInput.setWrapText(true);
		DoubleBinding inputPrefHeight = Bindings.createDoubleBinding(() -> {
			Double contentHeight = this.consoleInput.totalHeightEstimateProperty().getValue();
			return contentHeight != null ? contentHeight + INPUT_HEIGHT_BUFFER : Region.USE_COMPUTED_SIZE;
		}, this.consoleInput.totalHeightEstimateProperty());
		this.inputContainer.prefHeightProperty().bind(Bindings.createDoubleBinding(() -> {
			double contentHeight = Math.min(inputPrefHeight.get(), this.getHeight() * MAX_INPUT_HEIGHT_RATIO);
			double resizedHeight = this.resizedInputHeight.get();
			if (resizedHeight <= 0) {
				return contentHeight;
			}
			return Math.clamp(resizedHeight, contentHeight, this.getHeight() * MAX_RESIZED_INPUT_HEIGHT_RATIO);
		}, inputPrefHeight, this.resizedInputHeight, this.heightProperty()));

		this.inputResizeHandle.setOnMousePressed(e -> {
			this.resizeStartY = e.getScreenY();
			this.resizeStartHeight = this.inputContainer.getHeight();
			if (e.getClickCount() == 2) {
				this.resizedInputHeight.set(0.0);
			}
		});
		this.inputResizeHandle.setOnMouseDragged(e -> this.resizedInputHeight.set(Math.max(1.0, this.resizeStartHeight + this.resizeStartY - e.getScreenY())));
		this.visualizeButton.getItems().add(createDisabledMenuItem(this.i18n.translate("common.loading")));
		this.visualizeButton.setOnShowing(e -> this.showVisualizationCommands(this.visualizeButton.getItems(),
				this.consoleInput.getText().isBlank() && !this.history.isEmpty() ? this.history.getLast() : this.consoleInput.getText()));
	}

	private void executeSelectedHistoryEntry() {
		String selected = this.historyList.getSelectionModel().getSelectedItem();
		if (selected != null) {
			this.setInput(selected);
			this.trigger();
		}
	}

	private void setInput(String text) {
		this.historyPos = -1;
		this.consoleInput.replaceText(text);
		this.consoleInput.moveTo(this.consoleInput.getLength());
		this.consoleInput.requestFocus();
		this.consoleInput.requestFollowCaret();
	}

	private void showVisualizationCommands(ObservableList<MenuItem> items, String formula) {
		Trace trace = this.currentTrace.get();
		if (trace == null) {
			items.setAll(createDisabledMenuItem(this.i18n.translate("common.noModelLoaded")));
			return;
		} else if (formula.isBlank()) {
			items.setAll(createDisabledMenuItem(this.i18n.translate("consoles.b.visualize.noExpression")));
			return;
		}

		items.setAll(createDisabledMenuItem(this.i18n.translate("common.loading")));
		this.cliExecutor.submit(() -> DynamicVisualizationStage.getAllCommands(trace))
				.whenCompleteAsync((commands, exc) -> {
					if (exc != null) {
						LOGGER.error("Could not load visualization commands", exc);
						items.setAll(createDisabledMenuItem(this.i18n.translate("consoles.b.visualize.noCommands")));
						return;
					}

					List<MenuItem> commandItems = commands.stream()
							.filter(command -> command.getArity() > 0)
							.sorted(Comparator.comparing(DynamicCommandItem::getName, String.CASE_INSENSITIVE_ORDER))
							.map(command -> this.createVisualizationMenuItem(command, formula))
							.toList();
					if (commandItems.isEmpty()) {
						items.setAll(createDisabledMenuItem(this.i18n.translate("consoles.b.visualize.noCommands")));
					} else {
						items.setAll(commandItems);
					}
				}, this.fxExecutor);
	}

	private MenuItem createVisualizationMenuItem(DynamicCommandItem command, String formula) {
		MenuItem item = new MenuItem(command.getName());
		item.setDisable(!command.isAvailable());
		item.setOnAction(e -> {
			DynamicVisualizationStage stage = this.visualizationStageProvider.get();
			stage.show();
			stage.toFront();
			stage.selectCommand(command.getCommand(), formula);
		});
		return item;
	}

	private static MenuItem createDisabledMenuItem(String text) {
		MenuItem item = new MenuItem(text);
		item.setDisable(true);
		return item;
	}

	private void initializeHistoryContextMenu() {
		ContextMenu contextMenu = new ContextMenu();

		MenuItem copyItem = new MenuItem(this.i18n.translate("common.contextMenu.copy"));
		copyItem.setOnAction(e -> this.consoleHistory.copy());
		contextMenu.getItems().add(copyItem);

		MenuItem clearItem = new MenuItem(this.i18n.translate("common.contextMenu.clear"));
		clearItem.setOnAction(e -> this.handleClear());
		contextMenu.getItems().add(clearItem);

		MenuItem selectAllItem = new MenuItem(this.i18n.translate("common.contextMenu.selectAll"));
		selectAllItem.setOnAction(e -> this.consoleHistory.selectAll());
		contextMenu.getItems().add(selectAllItem);

		MenuItem useAsInputItem = new MenuItem(this.i18n.translate("consoles.b.contextMenu.useAsInput"));
		useAsInputItem.setOnAction(e -> this.setInput(this.consoleHistory.getSelectedText()));
		Menu visualizeSelectionMenu = new Menu(this.i18n.translate("consoles.b.contextMenu.visualizeSelection"));
		contextMenu.getItems().addAll(new SeparatorMenuItem(), useAsInputItem, visualizeSelectionMenu);
		contextMenu.setOnShowing(e -> {
			String selection = this.consoleHistory.getSelectedText();
			useAsInputItem.setDisable(selection.isBlank());
			visualizeSelectionMenu.setDisable(selection.isBlank());
			this.showVisualizationCommands(visualizeSelectionMenu.getItems(), selection);
		});

		this.consoleHistory.setContextMenu(contextMenu);
	}

	private void setHistoryPos(int newHistoryPos) {
		if (this.historyPos == -1) {
			this.savedText = this.consoleInput.getText();
		}

		this.historyPos = Math.clamp(newHistoryPos, -1, this.historyList.getItems().size() - 1);
		if (this.historyPos == -1) {
			this.consoleInput.replaceText(this.savedText);
			this.historyList.getSelectionModel().clearSelection();
			this.historyList.scrollTo(this.historyList.getItems().size());
		} else {
			String entry = this.historyList.getItems().get(this.historyPos);
			this.consoleInput.replaceText(entry);
			this.historyList.getSelectionModel().select(this.historyPos);
			this.historyList.scrollTo(this.historyPos);
		}
	}

	@FXML
	private void trigger() {
		if (!this.consoleInput.isEditable()) {
			return;
		}

		String input = this.consoleInput.getText();
		this.consoleInput.clear();

		if (input.isBlank()) {
			return;
		}

		this.consoleHistory.append(this.promptLabel.getText(), Set.of("console", "input"));

		int pos = this.consoleHistory.getCaretPosition();
		this.consoleHistory.append(input, Set.of());
		var styleSpans = this.consoleInput.computeCodeHighlighting(input);
		this.consoleHistory.setStyleSpans(pos, styleSpans);
		this.consoleHistory.append("\n", Set.of());

		this.savedText = "";
		this.setHistoryPos(-1);
		this.historyToggle.setSelected(false);
		this.history.add(input);

		this.consoleInput.setEditable(false);
		this.consoleInput.getBInterpreter().exec(input)
				.handleAsync((result, t) -> {
					if (t != null) {
						return null;
					}

					if (result.resultType() == ConsoleExecResultType.CLEAR) {
						this.handleClear();
						return null;
					}

					Collection<String> style = result.resultType() == ConsoleExecResultType.ERROR ? Set.of("console", "error", "output") : Set.of("console", "output");
					this.appendHistory(result.result(), style);

					this.consoleHistory.requestFollowCaret();
					return null;
				}, this.fxExecutor)
				.thenRunAsync(() -> this.consoleInput.setEditable(true), this.fxExecutor);
	}

	@FXML
	private void handleClear() {
		this.savedText = "";
		this.historyPos = -1;
		this.consoleHistory.clear();
		this.appendHistory(this.i18n.translate("consoles.b.header"), Set.of("console", "header"));
	}

	private void appendHistory(String paragraph, Collection<String> style) {
		this.consoleHistory.append((prettifyCheckBox.isSelected() ? FullValueStage.prettify(paragraph) : paragraph) + "\n", style);
	}

	private void appendHistoryWithoutDuplicates(String paragraph, Collection<String> style) {
		var paragraphs = this.consoleHistory.getParagraphs();
		int i = paragraphs.size() - 1;
		while (i >= 0) {
			String lastParagraph = paragraphs.get(i).getText();
			if (paragraph.equals(lastParagraph)) {
				return;
			}

			if (!lastParagraph.isBlank()) {
				break;
			}

			i--;
		}

		this.appendHistory(paragraph, style);
	}

	private static final class HistoryCell extends ListCell<String> {
		private HistoryCell() {
			this.setStyle("-fx-font-family: monospace;");
			this.setPrefWidth(0);
		}

		@Override
		protected void updateItem(String item, boolean empty) {
			super.updateItem(item, empty);
			if (empty || item == null) {
				this.setText(null);
				this.setTooltip(null);
			} else {
				this.setText(item.strip().replaceAll("\\s*\\R\\s*", " ↵ "));
				this.setTooltip(new Tooltip(item));
			}
		}
	}
}
