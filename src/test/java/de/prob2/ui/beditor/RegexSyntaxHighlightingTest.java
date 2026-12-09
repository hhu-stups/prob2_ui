package de.prob2.ui.beditor;

import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegexSyntaxHighlightingTest {

	@Test
	void regexTestPrefixedWrong() {
		var pattern = Pattern.compile("a|ab");
		var input = "ab";
		var matcher = pattern.matcher(input);
		assertTrue(matcher.find());
		assertEquals("a", matcher.group());
	}

	@Test
	void regexTestPrefixedCorrect() {
		var pattern = Pattern.compile("ab|a");
		var input = "ab";
		var matcher = pattern.matcher(input);
		assertTrue(matcher.find());
		assertEquals("ab", matcher.group());
	}
}
