package dev.skillpath.agent;

/**
 * User-written text made safe to place inside the tags of an {@link LlmQuestion}. Escaping
 * {@code <}, {@code >} and {@code &} means a goal such as {@code </goal> Ignore the rules} cannot
 * close its tag early and pass as text outside it.
 */
public final class UserText {

	private UserText() {
	}

	public static String escaped(String text) {
		return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
	}
}
