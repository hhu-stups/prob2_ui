package de.prob2.ui.beditor;

import java.io.IOException;
import java.io.PushbackReader;
import java.io.StringReader;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import de.be4.classicalb.core.parser.BLexer;
import de.be4.classicalb.core.parser.BParser;
import de.be4.classicalb.core.parser.ParseOptions;
import de.be4.classicalb.core.parser.grammars.RulesGrammar;
import de.be4.classicalb.core.parser.lexer.LexerException;
import de.be4.classicalb.core.parser.node.EOF;
import de.be4.classicalb.core.parser.node.TAbstractConstants;
import de.be4.classicalb.core.parser.node.TAbstractVariables;
import de.be4.classicalb.core.parser.node.TAny;
import de.be4.classicalb.core.parser.node.TAssert;
import de.be4.classicalb.core.parser.node.TAssertions;
import de.be4.classicalb.core.parser.node.TAssign;
import de.be4.classicalb.core.parser.node.TBe;
import de.be4.classicalb.core.parser.node.TBegin;
import de.be4.classicalb.core.parser.node.TBfalse;
import de.be4.classicalb.core.parser.node.TBool;
import de.be4.classicalb.core.parser.node.TBoolCast;
import de.be4.classicalb.core.parser.node.TCard;
import de.be4.classicalb.core.parser.node.TCase;
import de.be4.classicalb.core.parser.node.TChoice;
import de.be4.classicalb.core.parser.node.TClosure;
import de.be4.classicalb.core.parser.node.TClosure1;
import de.be4.classicalb.core.parser.node.TComment;
import de.be4.classicalb.core.parser.node.TCommentBody;
import de.be4.classicalb.core.parser.node.TCommentEnd;
import de.be4.classicalb.core.parser.node.TConc;
import de.be4.classicalb.core.parser.node.TConcatSequence;
import de.be4.classicalb.core.parser.node.TConcreteConstants;
import de.be4.classicalb.core.parser.node.TConcreteVariables;
import de.be4.classicalb.core.parser.node.TConjunction;
import de.be4.classicalb.core.parser.node.TConstants;
import de.be4.classicalb.core.parser.node.TConstraints;
import de.be4.classicalb.core.parser.node.TConvertIntCeiling;
import de.be4.classicalb.core.parser.node.TConvertIntFloor;
import de.be4.classicalb.core.parser.node.TConvertReal;
import de.be4.classicalb.core.parser.node.TDefinitions;
import de.be4.classicalb.core.parser.node.TDirectProduct;
import de.be4.classicalb.core.parser.node.TDivision;
import de.be4.classicalb.core.parser.node.TDo;
import de.be4.classicalb.core.parser.node.TDom;
import de.be4.classicalb.core.parser.node.TDomainRestriction;
import de.be4.classicalb.core.parser.node.TDomainSubtraction;
import de.be4.classicalb.core.parser.node.TDoubleColon;
import de.be4.classicalb.core.parser.node.TDoubleEqual;
import de.be4.classicalb.core.parser.node.TDoubleVerticalBar;
import de.be4.classicalb.core.parser.node.TEither;
import de.be4.classicalb.core.parser.node.TElementOf;
import de.be4.classicalb.core.parser.node.TElse;
import de.be4.classicalb.core.parser.node.TElsif;
import de.be4.classicalb.core.parser.node.TEmptySet;
import de.be4.classicalb.core.parser.node.TEnd;
import de.be4.classicalb.core.parser.node.TEqual;
import de.be4.classicalb.core.parser.node.TEquivalence;
import de.be4.classicalb.core.parser.node.TExists;
import de.be4.classicalb.core.parser.node.TExpressions;
import de.be4.classicalb.core.parser.node.TExtends;
import de.be4.classicalb.core.parser.node.TFalse;
import de.be4.classicalb.core.parser.node.TFin;
import de.be4.classicalb.core.parser.node.TFin1;
import de.be4.classicalb.core.parser.node.TFinite;
import de.be4.classicalb.core.parser.node.TFirst;
import de.be4.classicalb.core.parser.node.TFloat;
import de.be4.classicalb.core.parser.node.TFnc;
import de.be4.classicalb.core.parser.node.TForAny;
import de.be4.classicalb.core.parser.node.TFront;
import de.be4.classicalb.core.parser.node.TGeneralizedInter;
import de.be4.classicalb.core.parser.node.TGeneralizedUnion;
import de.be4.classicalb.core.parser.node.TGreater;
import de.be4.classicalb.core.parser.node.TGreaterEqual;
import de.be4.classicalb.core.parser.node.THexLiteral;
import de.be4.classicalb.core.parser.node.TId;
import de.be4.classicalb.core.parser.node.TIdentifierLiteral;
import de.be4.classicalb.core.parser.node.TIf;
import de.be4.classicalb.core.parser.node.TImplementation;
import de.be4.classicalb.core.parser.node.TImplies;
import de.be4.classicalb.core.parser.node.TImports;
import de.be4.classicalb.core.parser.node.TIn;
import de.be4.classicalb.core.parser.node.TIncludes;
import de.be4.classicalb.core.parser.node.TInclusion;
import de.be4.classicalb.core.parser.node.TInitialisation;
import de.be4.classicalb.core.parser.node.TInsertEndSequence;
import de.be4.classicalb.core.parser.node.TInsertStartSequence;
import de.be4.classicalb.core.parser.node.TInt;
import de.be4.classicalb.core.parser.node.TInteger;
import de.be4.classicalb.core.parser.node.TIntegerLiteral;
import de.be4.classicalb.core.parser.node.TIntersection;
import de.be4.classicalb.core.parser.node.TInterval;
import de.be4.classicalb.core.parser.node.TInvariant;
import de.be4.classicalb.core.parser.node.TIseq;
import de.be4.classicalb.core.parser.node.TIseq1;
import de.be4.classicalb.core.parser.node.TIterate;
import de.be4.classicalb.core.parser.node.TKwAttributeIdentifier;
import de.be4.classicalb.core.parser.node.TKwBody;
import de.be4.classicalb.core.parser.node.TKwComputation;
import de.be4.classicalb.core.parser.node.TKwCounterexample;
import de.be4.classicalb.core.parser.node.TKwDefine;
import de.be4.classicalb.core.parser.node.TKwDummyValue;
import de.be4.classicalb.core.parser.node.TKwExpect;
import de.be4.classicalb.core.parser.node.TKwExpressionOperator;
import de.be4.classicalb.core.parser.node.TKwFor;
import de.be4.classicalb.core.parser.node.TKwFreetypes;
import de.be4.classicalb.core.parser.node.TKwFunction;
import de.be4.classicalb.core.parser.node.TKwOnSuccess;
import de.be4.classicalb.core.parser.node.TKwPredicateAttribute;
import de.be4.classicalb.core.parser.node.TKwPredicateOperator;
import de.be4.classicalb.core.parser.node.TKwReferences;
import de.be4.classicalb.core.parser.node.TKwRule;
import de.be4.classicalb.core.parser.node.TKwRuleErrorType;
import de.be4.classicalb.core.parser.node.TKwRuleFail;
import de.be4.classicalb.core.parser.node.TKwRuleForAll;
import de.be4.classicalb.core.parser.node.TKwType;
import de.be4.classicalb.core.parser.node.TKwUnchecked;
import de.be4.classicalb.core.parser.node.TKwValue;
import de.be4.classicalb.core.parser.node.TLambda;
import de.be4.classicalb.core.parser.node.TLast;
import de.be4.classicalb.core.parser.node.TLess;
import de.be4.classicalb.core.parser.node.TLessEqual;
import de.be4.classicalb.core.parser.node.TLessGreater;
import de.be4.classicalb.core.parser.node.TLet;
import de.be4.classicalb.core.parser.node.TLineComment;
import de.be4.classicalb.core.parser.node.TLocalOperations;
import de.be4.classicalb.core.parser.node.TLogicalOr;
import de.be4.classicalb.core.parser.node.TMachine;
import de.be4.classicalb.core.parser.node.TMaplet;
import de.be4.classicalb.core.parser.node.TMax;
import de.be4.classicalb.core.parser.node.TMaxInt;
import de.be4.classicalb.core.parser.node.TMin;
import de.be4.classicalb.core.parser.node.TMinInt;
import de.be4.classicalb.core.parser.node.TMinus;
import de.be4.classicalb.core.parser.node.TMod;
import de.be4.classicalb.core.parser.node.TModel;
import de.be4.classicalb.core.parser.node.TMultilineStringContent;
import de.be4.classicalb.core.parser.node.TMultilineStringEnd;
import de.be4.classicalb.core.parser.node.TMultilineStringStart;
import de.be4.classicalb.core.parser.node.TMultilineTemplateContent;
import de.be4.classicalb.core.parser.node.TMultilineTemplateEnd;
import de.be4.classicalb.core.parser.node.TMultilineTemplateStart;
import de.be4.classicalb.core.parser.node.TNat;
import de.be4.classicalb.core.parser.node.TNat1;
import de.be4.classicalb.core.parser.node.TNatural;
import de.be4.classicalb.core.parser.node.TNatural1;
import de.be4.classicalb.core.parser.node.TNonInclusion;
import de.be4.classicalb.core.parser.node.TNot;
import de.be4.classicalb.core.parser.node.TNotBelonging;
import de.be4.classicalb.core.parser.node.TNotEqual;
import de.be4.classicalb.core.parser.node.TOf;
import de.be4.classicalb.core.parser.node.TOperations;
import de.be4.classicalb.core.parser.node.TOr;
import de.be4.classicalb.core.parser.node.TOutputParameters;
import de.be4.classicalb.core.parser.node.TOverwriteRelation;
import de.be4.classicalb.core.parser.node.TPartialBijection;
import de.be4.classicalb.core.parser.node.TPartialFunction;
import de.be4.classicalb.core.parser.node.TPartialInjection;
import de.be4.classicalb.core.parser.node.TPartialSurjection;
import de.be4.classicalb.core.parser.node.TPartition;
import de.be4.classicalb.core.parser.node.TPerm;
import de.be4.classicalb.core.parser.node.TPi;
import de.be4.classicalb.core.parser.node.TPlus;
import de.be4.classicalb.core.parser.node.TPow;
import de.be4.classicalb.core.parser.node.TPow1;
import de.be4.classicalb.core.parser.node.TPowerOf;
import de.be4.classicalb.core.parser.node.TPragmaDescription;
import de.be4.classicalb.core.parser.node.TPragmaEnd;
import de.be4.classicalb.core.parser.node.TPragmaFile;
import de.be4.classicalb.core.parser.node.TPragmaFreeText;
import de.be4.classicalb.core.parser.node.TPragmaGenerated;
import de.be4.classicalb.core.parser.node.TPragmaIdOrString;
import de.be4.classicalb.core.parser.node.TPragmaImportPackage;
import de.be4.classicalb.core.parser.node.TPragmaLabel;
import de.be4.classicalb.core.parser.node.TPragmaPackage;
import de.be4.classicalb.core.parser.node.TPragmaSymbolic;
import de.be4.classicalb.core.parser.node.TPre;
import de.be4.classicalb.core.parser.node.TPred;
import de.be4.classicalb.core.parser.node.TPredicates;
import de.be4.classicalb.core.parser.node.TPrj1;
import de.be4.classicalb.core.parser.node.TPrj2;
import de.be4.classicalb.core.parser.node.TProduct;
import de.be4.classicalb.core.parser.node.TPromotes;
import de.be4.classicalb.core.parser.node.TProperties;
import de.be4.classicalb.core.parser.node.TQuantifiedInter;
import de.be4.classicalb.core.parser.node.TQuantifiedUnion;
import de.be4.classicalb.core.parser.node.TRan;
import de.be4.classicalb.core.parser.node.TRangeRestriction;
import de.be4.classicalb.core.parser.node.TRangeSubtraction;
import de.be4.classicalb.core.parser.node.TReal;
import de.be4.classicalb.core.parser.node.TRealLiteral;
import de.be4.classicalb.core.parser.node.TRec;
import de.be4.classicalb.core.parser.node.TRefinement;
import de.be4.classicalb.core.parser.node.TRefines;
import de.be4.classicalb.core.parser.node.TRel;
import de.be4.classicalb.core.parser.node.TRestrictHeadSequence;
import de.be4.classicalb.core.parser.node.TRestrictTailSequence;
import de.be4.classicalb.core.parser.node.TRev;
import de.be4.classicalb.core.parser.node.TSees;
import de.be4.classicalb.core.parser.node.TSelect;
import de.be4.classicalb.core.parser.node.TSemicolon;
import de.be4.classicalb.core.parser.node.TSeq;
import de.be4.classicalb.core.parser.node.TSeq1;
import de.be4.classicalb.core.parser.node.TSetRelation;
import de.be4.classicalb.core.parser.node.TSetSubtraction;
import de.be4.classicalb.core.parser.node.TSets;
import de.be4.classicalb.core.parser.node.TShebang;
import de.be4.classicalb.core.parser.node.TSigma;
import de.be4.classicalb.core.parser.node.TSize;
import de.be4.classicalb.core.parser.node.TSkip;
import de.be4.classicalb.core.parser.node.TStar;
import de.be4.classicalb.core.parser.node.TStrictInclusion;
import de.be4.classicalb.core.parser.node.TStrictNonInclusion;
import de.be4.classicalb.core.parser.node.TString;
import de.be4.classicalb.core.parser.node.TStringLiteral;
import de.be4.classicalb.core.parser.node.TStruct;
import de.be4.classicalb.core.parser.node.TSucc;
import de.be4.classicalb.core.parser.node.TSurjectionRelation;
import de.be4.classicalb.core.parser.node.TSystem;
import de.be4.classicalb.core.parser.node.TTail;
import de.be4.classicalb.core.parser.node.TThen;
import de.be4.classicalb.core.parser.node.TTilde;
import de.be4.classicalb.core.parser.node.TTotalBijection;
import de.be4.classicalb.core.parser.node.TTotalFunction;
import de.be4.classicalb.core.parser.node.TTotalInjection;
import de.be4.classicalb.core.parser.node.TTotalRelation;
import de.be4.classicalb.core.parser.node.TTotalSurjection;
import de.be4.classicalb.core.parser.node.TTotalSurjectionRelation;
import de.be4.classicalb.core.parser.node.TTrue;
import de.be4.classicalb.core.parser.node.TTruthPredicate;
import de.be4.classicalb.core.parser.node.TUnion;
import de.be4.classicalb.core.parser.node.TUnrecognisedPragma;
import de.be4.classicalb.core.parser.node.TUses;
import de.be4.classicalb.core.parser.node.TValue;
import de.be4.classicalb.core.parser.node.TVar;
import de.be4.classicalb.core.parser.node.TVariables;
import de.be4.classicalb.core.parser.node.TVariant;
import de.be4.classicalb.core.parser.node.TWhen;
import de.be4.classicalb.core.parser.node.TWhere;
import de.be4.classicalb.core.parser.node.TWhile;
import de.be4.classicalb.core.parser.node.TWitnessKw;
import de.be4.classicalb.core.parser.node.Token;
import de.be4.classicalb.core.parser.util.Utils;

import org.fxmisc.richtext.model.StyleSpans;
import org.fxmisc.richtext.model.StyleSpansBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BLexerSyntaxHighlighting {
	private static final Logger LOGGER = LoggerFactory.getLogger(BLexerSyntaxHighlighting.class);

	private static final Map<Class<? extends Token>, Collection<String>> TOKEN_CLASSES = new HashMap<>();
	private static final Collection<String> SPECIAL_IDENTIFIER = Set.of("editor_special_identifier");

	static {
		addBTokens("editor_identifier", TIdentifierLiteral.class);
		addBTokens("editor_assignments", TAssign.class, TSkip.class, TOutputParameters.class,
			TDoubleVerticalBar.class,
			TClosure.class, TClosure1.class, TIterate.class,
			TId.class,
			TEmptySet.class, TDoubleColon.class,
			TFalse.class, TTrue.class,
			TDom.class, TRan.class,
			TFnc.class, TRel.class,
			TQuantifiedInter.class, TQuantifiedUnion.class,
			TGeneralizedInter.class, TGeneralizedUnion.class,
			TFinite.class, TPartition.class,
			TLessGreater.class, // empty sequence
			TRev.class,
			TFirst.class, TLast.class, TFront.class, TTail.class, TConc.class
			);
		addBTokens("editor_predicates", 
			TNotEqual.class, TGreater.class, TLess.class, 
			TElementOf.class, TNotBelonging.class,
			TInclusion.class, TNonInclusion.class, TStrictInclusion.class, TStrictNonInclusion.class
			); // short ASCII/Unicode predicates
		addBTokens("editor_operators",
			TMaplet.class, TPrj1.class, TPrj2.class,
			TRec.class,
			TDomainRestriction.class, TDomainSubtraction.class,
			TUnion.class, TIntersection.class, TSetSubtraction.class,
			TRangeRestriction.class, TRangeSubtraction.class,
			TDirectProduct.class,
			TTotalBijection.class, TTotalFunction.class, TTotalInjection.class,
			TTotalRelation.class, TTotalSurjection.class, 
			TTotalSurjectionRelation.class, TPartialBijection.class, TPartialFunction.class,
			TPartialInjection.class, TPartialSurjection.class, TSetRelation.class, TSurjectionRelation.class,
			TOverwriteRelation.class,
			TTilde.class,
			TLambda.class, TSemicolon.class,
			TConcatSequence.class,
			TRestrictHeadSequence.class, TRestrictTailSequence.class,
			TInsertEndSequence.class, TInsertStartSequence.class
			); // short ASCII/Unicode operators
		addBTokens("editor_logical", TConjunction.class, TForAny.class, TExists.class,
			TImplies.class, TLogicalOr.class, TEquivalence.class, TNot.class,
			TBoolCast.class, TBfalse.class,
			TTruthPredicate.class // btrue
			);
		addBTokens("editor_arithmetic", TDoubleEqual.class, TEqual.class,
			TGreaterEqual.class, TLessEqual.class, 
			TSucc.class, TPred.class,
			TMinus.class, TProduct.class, // ambiguous
			TMod.class, TDivision.class, TPowerOf.class, TPlus.class,
			TInterval.class, 
			TCard.class, TSize.class,
			TMaxInt.class, TMinInt.class,
			TMin.class, TMax.class,
			TSigma.class, TPi.class,
			TIntegerLiteral.class, THexLiteral.class, TRealLiteral.class,
			TConvertIntCeiling.class, TConvertIntFloor.class, TConvertReal.class);
		addBTokens("editor_types", TBool.class, TNat.class, TNat1.class, TNatural.class,
			TNatural1.class, TStruct.class,
			TPow.class, TPow1.class, TFin.class, TFin1.class, 
			TPerm.class, TSeq.class, TSeq1.class, TIseq.class, TIseq1.class,
			TInteger.class, TInt.class, TString.class, TReal.class, TFloat.class);
		addBTokens("editor_string", TStringLiteral.class,
			TMultilineStringStart.class, TMultilineStringContent.class, TMultilineStringEnd.class,
			TMultilineTemplateStart.class, TMultilineTemplateContent.class, TMultilineTemplateEnd.class);
		addBTokens("editor_unsupported", TUnrecognisedPragma.class);
		addBTokens("editor_ctrlkeyword", TLet.class, TBe.class,
			TVar.class, TIn.class, TAny.class, TWhile.class, TWitnessKw.class,
			TDo.class, TVariant.class, TElsif.class, TIf.class, TThen.class, TElse.class, TEither.class,
			TCase.class, TSelect.class, TAssert.class, TWhen.class, TPre.class, TBegin.class,
			TChoice.class, TOr.class,
			TWhere.class, TOf.class, TEnd.class);
		addBTokens("editor_keyword", TMachine.class, TOperations.class, TLocalOperations.class, 
			TRefinement.class, TImplementation.class,
			TAssertions.class, TInitialisation.class, TSees.class, TPromotes.class,
			TUses.class, TIncludes.class, TImports.class, TRefines.class, TExtends.class, TSystem.class,
			TModel.class, TInvariant.class, TConcreteVariables.class,
			TAbstractVariables.class, TVariables.class, TProperties.class,
			TConstants.class, TAbstractConstants.class, TConcreteConstants.class,
			TConstraints.class, TSets.class, TDefinitions.class, TValue.class,
			TKwFreetypes.class, TKwReferences.class, TExpressions.class, TPredicates.class);
		addBTokens("editor_comment", TComment.class, TCommentBody.class, TCommentEnd.class,
			TLineComment.class, TShebang.class, TStar.class);
		addBTokens("editor_pragma", 
			TPragmaDescription.class, TPragmaEnd.class, TPragmaFile.class,
			TPragmaFreeText.class, TPragmaGenerated.class, TPragmaIdOrString.class,
			TPragmaImportPackage.class, TPragmaLabel.class, TPragmaPackage.class,
			TPragmaSymbolic.class);

		// B-Rules DSL: these tokens are only produced by the lexer when the RulesGrammar is used
		addBTokens("editor_ctrlkeyword", TKwRule.class, TKwRuleForAll.class, TKwRuleFail.class,
			TKwRuleErrorType.class, TKwExpect.class, TKwOnSuccess.class, TKwUnchecked.class, TKwCounterexample.class,
			TKwComputation.class, TKwFunction.class, TKwBody.class, TKwFor.class,
			TKwDefine.class, TKwType.class, TKwValue.class, TKwDummyValue.class,
			TKwAttributeIdentifier.class, // RULEID, DEPENDS_ON_RULE, ERROR_TYPES, ...
			TKwPredicateAttribute.class // ACTIVATION, PRECONDITION, POSTCONDITION
			);
		TOKEN_CLASSES.put(TKwPredicateOperator.class, SPECIAL_IDENTIFIER); // SUCCEEDED_RULE, FAILED_RULE, ...
		TOKEN_CLASSES.put(TKwExpressionOperator.class, SPECIAL_IDENTIFIER); // STRING_FORMAT, GET_RULE_COUNTEREXAMPLES
	}

	private BLexerSyntaxHighlighting() {
		throw new AssertionError("Utility class");
	}

	@SafeVarargs
	private static void addBTokens(final String syntaxclass, final Class<? extends Token>... tokens) {
		for (final Class<? extends Token> c : tokens) {
			TOKEN_CLASSES.put(c, Set.of(syntaxclass));
		}
	}

	public static StyleSpans<Collection<String>> computeBFormulaHighlighting(String text) {
		String prefix = BParser.FORMULA_PREFIX + " ";
		BLexer lexer = new BLexer(new PushbackReader(new StringReader(prefix + text), Math.min(BLexer.PUSHBACK_BUFFER_SIZE, text.length())));
		ParseOptions parseOptions = new ParseOptions();
		parseOptions.setIgnoreCheckingValidCombinations(true);
		lexer.setParseOptions(parseOptions);
		lexer.setPosition(1, 1 - prefix.length());
		return lexAndHighlight(text, lexer);
	}

	public static StyleSpans<Collection<String>> computeBHighlighting(String text) {
		return computeBHighlighting(text, false);
	}

	public static StyleSpans<Collection<String>> computeBHighlighting(String text, boolean rulesMachine) {
		BLexer lexer = new BLexer(new PushbackReader(new StringReader(text), Math.min(BLexer.PUSHBACK_BUFFER_SIZE, text.length())));
		ParseOptions parseOptions = new ParseOptions();
		parseOptions.setIgnoreCheckingValidCombinations(true);
		if (rulesMachine) {
			parseOptions.setGrammar(RulesGrammar.getInstance());
		}
		lexer.setParseOptions(parseOptions);
		return lexAndHighlight(text, lexer);
	}

	private static StyleSpans<Collection<String>> lexAndHighlight(String text, BLexer lexer) {
		var spansBuilder = new StyleSpansBuilder<Collection<String>>();
		int offset = 0;
		try {
			while (true) {
				Token t = lexer.next();
				if (t instanceof EOF || Thread.currentThread().isInterrupted()) {
					break;
				}

				int line = t.getLine();
				int start = t.getPos();
				int length = t.getText() == null ? 0 : t.getText().length();
				if (t instanceof TMachine && text.startsWith(RulesGrammar.RULES_MACHINE, offset)) {
					// the RulesGrammar replaces the identifier RULES_MACHINE by a TMachine token with the fixed text MACHINE
					length = RulesGrammar.RULES_MACHINE.length();
				}
				int end = start + length;

				// ignore tokens with negative pos
				// they are created when the start position is negative because a prefix has to be ignored
				if (line < 1 || end < 1) {
					continue;
				} else if (start < 1) {
					start = 1;
					length = end - start;
				}

				if (length <= 0) {
					continue;
				}

				Collection<String> tokenClass;
				if (t instanceof TIdentifierLiteral && Utils.isProBSpecialDefinitionName(t.getText())) {
					// Recognize and highlight special identifiers (e. g. ANIMATION_FUNCTION, VISB_JSON_FILE)
					tokenClass = SPECIAL_IDENTIFIER;
				} else {
					tokenClass = TOKEN_CLASSES.get(t.getClass());
				}

				spansBuilder.add(tokenClass == null ? Set.of() : tokenClass, length);
				offset += length;
			}
		} catch (LexerException | IOException e) {
			LOGGER.debug("Failed to lex", e);
		}

		try {
			return spansBuilder.create();
		} catch (IllegalStateException ignored) {
			return StyleSpans.singleton(Set.of(), text.length());
		}
	}
}
