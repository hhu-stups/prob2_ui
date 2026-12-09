package de.prob2.ui.beditor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;

import org.fxmisc.richtext.model.StyleSpan;
import org.fxmisc.richtext.model.StyleSpans;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BLexerSyntaxHighlightingTest {

	private record Highlighted(String text, Collection<String> style) {}

	private static List<Highlighted> highlighted(String text, StyleSpans<Collection<String>> spans) {
		assertEquals(text.length(), spans.length());
		var result = new ArrayList<Highlighted>();
		int offset = 0;
		for (StyleSpan<Collection<String>> span : spans) {
			String part = text.substring(offset, offset + span.getLength());
			if (!part.isBlank()) {
				result.add(new Highlighted(part, span.getStyle()));
			}
			offset += span.getLength();
		}
		return result;
	}

	private static final String RULES_MACHINE = """
		RULES_MACHINE Rules
		REFERENCES Other
		OPERATIONS
		  RULE r1
		  RULEID id1
		  DEPENDS_ON_RULE r0
		  ACTIVATION SUCCEEDED_RULE(r0)
		  BODY
		    RULE_FORALL x WHERE x : 1..3 EXPECT x > 0 COUNTEREXAMPLE STRING_FORMAT("~w", x) END
		  END
		END""";

	@Test
	void rulesDslKeywords() {
		var tokens = highlighted(RULES_MACHINE, BLexerSyntaxHighlighting.computeBHighlighting(RULES_MACHINE,true));

		var keyword = Set.of("editor_keyword");
		var ctrlKeyword = Set.of("editor_ctrlkeyword");
		var special = Set.of("editor_special_identifier");
		var identifier = Set.of("editor_identifier");
		assertEquals(List.of(
			new Highlighted("RULES_MACHINE", keyword), new Highlighted("Rules", identifier),
			new Highlighted("REFERENCES", keyword), new Highlighted("Other", identifier),
			new Highlighted("OPERATIONS", keyword),
			new Highlighted("RULE", ctrlKeyword), new Highlighted("r1", identifier),
			new Highlighted("RULEID", ctrlKeyword), new Highlighted("id1", identifier),
			new Highlighted("DEPENDS_ON_RULE", ctrlKeyword), new Highlighted("r0", identifier),
			new Highlighted("ACTIVATION", ctrlKeyword), new Highlighted("SUCCEEDED_RULE", special)
		), tokens.subList(0, 13));
		assertTrue(tokens.contains(new Highlighted("BODY", ctrlKeyword)), tokens::toString);
		assertTrue(tokens.contains(new Highlighted("RULE_FORALL", ctrlKeyword)), tokens::toString);
		assertTrue(tokens.contains(new Highlighted("EXPECT", ctrlKeyword)), tokens::toString);
		assertTrue(tokens.contains(new Highlighted("COUNTEREXAMPLE", ctrlKeyword)), tokens::toString);
		assertTrue(tokens.contains(new Highlighted("STRING_FORMAT", special)), tokens::toString);
		assertEquals(new Highlighted("END", ctrlKeyword), tokens.getLast());
	}

	@Test
	void rulesDslKeywordsAreIdentifiersInClassicalB() {
		var text = "MACHINE M\nCONSTANTS BODY, RULE\nPROPERTIES BODY = RULE\nEND";
		var tokens = highlighted(text, BLexerSyntaxHighlighting.computeBHighlighting(text));
		assertTrue(tokens.contains(new Highlighted("BODY", Set.of("editor_identifier"))), tokens::toString);
		assertTrue(tokens.contains(new Highlighted("RULE", Set.of("editor_identifier"))), tokens::toString);
	}
}
