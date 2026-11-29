package de.prob2.ui.rulevalidation;

import com.google.inject.Singleton;
import de.be4.classicalb.core.parser.rules.AbstractOperation;
import de.be4.classicalb.core.parser.rules.ComputationOperation;
import de.be4.classicalb.core.parser.rules.RuleOperation;
import de.prob.animator.domainobjects.IdentifierNotInitialised;
import de.prob.model.brules.*;
import de.prob.statespace.State;
import de.prob.statespace.Trace;
import javafx.application.Platform;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;

import java.util.*;

/**
 * @author Christoph Heinzen
 * @since 20.12.17
 */
@Singleton
public final class RulesDataModel {
	private static final IdentifierNotInitialised IDENTIFIER_NOT_INITIALISED = new IdentifierNotInitialised(new ArrayList<>());

	private RulesModel model;

	// dynamic information about the loaded rules machine
	private final Map<String, SimpleObjectProperty<Object>> ruleValueMap = new HashMap<>();
	private final Map<String, SimpleObjectProperty<Object>> computationValueMap = new HashMap<>();
	// static information about the loaded rules machine
	private final Map<String, RuleOperation> ruleMap = new LinkedHashMap<>();
	private final Map<String, ComputationOperation> computationMap = new LinkedHashMap<>();
	private Map<AbstractOperation, OperationStatus> operationStatusMap = Collections.emptyMap();

	// Summary properties
	private final SimpleStringProperty failedRules = new SimpleStringProperty("-");
	private final SimpleStringProperty successRules = new SimpleStringProperty("-");
	private final SimpleStringProperty notCheckedRules = new SimpleStringProperty("-");
	private final SimpleStringProperty disabledRules = new SimpleStringProperty("-");

	// Methods to access properties
	public Map<String, SimpleObjectProperty<Object>> getRuleValueMap() {
		return ruleValueMap;
	}
	public SimpleObjectProperty<Object> getRuleValue(String rule) {
		return ruleValueMap.get(rule);
	}
	public Map<String, RuleOperation> getRuleMap() {
		return ruleMap;
	}
	public Map<String, SimpleObjectProperty<Object>> getComputationValueMap() {
		return computationValueMap;
	}
	public Map<String, ComputationOperation> getComputationMap() {
		return computationMap;
	}
	public SimpleObjectProperty<Object> getComputationValue(String computation) {
		return computationValueMap.get(computation);
	}
	public SimpleStringProperty failedRulesProperty() {
		return failedRules;
	}
	public SimpleStringProperty successRulesProperty() {
		return successRules;
	}
	public SimpleStringProperty notCheckedRulesProperty() {
		return notCheckedRules;
	}
	public SimpleStringProperty disabledRulesProperty() {
		return disabledRules;
	}

	void initialize(RulesModel newModel) {
		this.model = newModel;
		this.ruleMap.clear();
		this.computationMap.clear();
		this.ruleValueMap.clear();
		this.computationValueMap.clear();

		List<String> sortedOp = new ArrayList<>(model.getRulesProject().getOperationsMap().keySet());
		Collections.sort(sortedOp);

		for (String name : sortedOp) {
			AbstractOperation op = model.getRulesProject().getOperationsMap().get(name);
			if (op instanceof RuleOperation) {
				ruleMap.put(name, (RuleOperation) op);
				ruleValueMap.put(name, new SimpleObjectProperty<>(IDENTIFIER_NOT_INITIALISED));
			}
			else if (op instanceof ComputationOperation) {
				computationMap.put(name, (ComputationOperation) op);
				computationValueMap.put(name, new SimpleObjectProperty<>(IDENTIFIER_NOT_INITIALISED));
			}
		}
	}

	void update(Trace newTrace) {
		final RulesModel currentModel = this.model;
		final State currentState = newTrace.getCurrentState();
		if (currentModel == null) {
			return;
		}
		if (currentState.isInitialised()) {
			final Map<AbstractOperation, OperationStatus> statuses = OperationStatuses.getStatuses(currentModel, currentState);
			final RuleResults ruleResults = new RuleResults(currentModel.getRulesProject(), currentState, -1, -1, -1);
			Platform.runLater(() -> {
				if (this.model != currentModel) {
					return;
				}
				operationStatusMap = statuses;
				updateRuleResults(ruleResults);
				updateComputationResults(statuses);
			});
		} else {
			Platform.runLater(() -> {
				if (this.model != currentModel) {
					return;
				}
				operationStatusMap = Collections.emptyMap();
				for (SimpleObjectProperty<Object> prop : ruleValueMap.values()) {
					prop.set(IDENTIFIER_NOT_INITIALISED);
				}
				for (SimpleObjectProperty<Object> prop : computationValueMap.values()) {
					prop.set(IDENTIFIER_NOT_INITIALISED);
				}
				resetSummary();
			});
		}
	}

	void clear() {
		operationStatusMap = Collections.emptyMap();
		resetSummary();
	}

	private void resetSummary() {
		failedRules.set("-");
		successRules.set("-");
		notCheckedRules.set("-");
		disabledRules.set("-");
	}

	private static void setAndForceUpdate(SimpleObjectProperty<Object> prop, Object value) {
		if (Objects.equals(prop.get(), value)) {
			prop.set(null); // trigger listener for update of dependency items
		}
		prop.set(value);
	}

	private void updateRuleResults(RuleResults ruleResults) {
		int notCheckableCounter = 0;
		for (Map.Entry<String, SimpleObjectProperty<Object>> entry : ruleValueMap.entrySet()) {
			RuleResult result = ruleResults.getRuleResultMap().get(entry.getKey());
			setAndForceUpdate(entry.getValue(), result);
			if (result != null && result.getRuleState() == RuleStatus.NOT_CHECKED
					&& (!result.getFailedDependencies().isEmpty() || !getDisabledDependencies(entry.getKey()).isEmpty())) {
				notCheckableCounter++;
			}
		}

		//update summary
		RuleResults.ResultSummary summary = ruleResults.getSummary();
		failedRules.set(String.valueOf(summary.numberOfRulesFailed));
		successRules.set(String.valueOf(summary.numberOfRulesSucceeded));
		notCheckedRules.set((summary.numberOfRulesNotChecked - notCheckableCounter) + " (" + notCheckableCounter + ")");
		disabledRules.set(String.valueOf(summary.numberOfRulesDisabled));
	}

	private void updateComputationResults(Map<AbstractOperation, OperationStatus> statuses) {
		statuses.forEach((op, result) -> {
			SimpleObjectProperty<Object> prop = computationValueMap.get(op.getName());
			if (prop != null) {
				setAndForceUpdate(prop, result);
			}
		});
	}

	public List<String> getFailedDependenciesOfComputation(String comp) {
		List<String> failedDependencies = new ArrayList<>();
		for (AbstractOperation op : computationMap.get(comp).getTransitiveDependencies()) {
			if (op instanceof RuleOperation && operationStatusMap.get(op) == RuleStatus.FAIL) {
				failedDependencies.add(op.getName());
			}
		}
		Collections.sort(failedDependencies);
		return failedDependencies;
	}

	public List<String> getNotCheckedDependenciesOfComputation(String comp) {
		List<String> notCheckedDependencies = new ArrayList<>();
		for (AbstractOperation op : getComputationMap().get(comp).getTransitiveDependencies()) {
			if (op instanceof RuleOperation && operationStatusMap.get(op) == RuleStatus.NOT_CHECKED) {
				notCheckedDependencies.add(op.getName());
			} else if (op instanceof ComputationOperation && operationStatusMap.get(op) == ComputationStatus.NOT_EXECUTED) {
				notCheckedDependencies.add(op.getName());
			}
		}
		Collections.sort(notCheckedDependencies);
		return notCheckedDependencies;
	}

	public List<String> getDisabledDependencies(String operation) {
		Set<AbstractOperation> dependencies = new HashSet<>();
		if (ruleMap.containsKey(operation)) {
			dependencies = ruleMap.get(operation).getTransitiveDependencies();
		} else if (computationMap.containsKey(operation)) {
			dependencies = computationMap.get(operation).getTransitiveDependencies();
		}

		List<String> disableDependencies = new ArrayList<>();
		for (AbstractOperation op : dependencies) {
			if (op instanceof RuleOperation && operationStatusMap.get(op) == RuleStatus.DISABLED) {
				disableDependencies.add(op.getName());
			} else if (op instanceof ComputationOperation && operationStatusMap.get(op) == ComputationStatus.DISABLED) {
				disableDependencies.add(op.getName());
			}
		}
		Collections.sort(disableDependencies);
		return disableDependencies;
	}
}
