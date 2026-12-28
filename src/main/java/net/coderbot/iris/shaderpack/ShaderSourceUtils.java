package net.coderbot.iris.shaderpack;

/**
 * Small comment-aware helpers for shader source parsers. Comment characters are
 * masked with spaces so offsets in the original source remain unchanged.
 */
public final class ShaderSourceUtils {
	private ShaderSourceUtils() {
	}

	public static final class CommentState {
		private boolean inBlockComment;
	}

	public static String maskComments(String line, CommentState state) {
		char[] masked = line.toCharArray();
		boolean inString = false;
		boolean inChar = false;
		boolean escaped = false;

		for (int i = 0; i < masked.length; i++) {
			char current = line.charAt(i);
			char next = i + 1 < line.length() ? line.charAt(i + 1) : 0;

			if (state.inBlockComment) {
				masked[i] = ' ';
				if (current == '*' && next == '/') {
					masked[i + 1] = ' ';
					i++;
					state.inBlockComment = false;
				}
				continue;
			}

			if (inString || inChar) {
				if (escaped) {
					escaped = false;
				} else if (current == '\\') {
					escaped = true;
				} else if (inString && current == '"') {
					inString = false;
				} else if (inChar && current == '\'') {
					inChar = false;
				}
				continue;
			}

			if (current == '/' && next == '/') {
				for (int j = i; j < masked.length; j++) {
					masked[j] = ' ';
				}
				break;
			}

			if (current == '/' && next == '*') {
				masked[i] = ' ';
				masked[i + 1] = ' ';
				i++;
				state.inBlockComment = true;
				continue;
			}

			if (current == '"') {
				inString = true;
			} else if (current == '\'') {
				inChar = true;
			}
		}

		return new String(masked);
	}

	public static String replaceDirective(String source, String directive, String replacement) {
		StringBuilder result = new StringBuilder(source.length());
		CommentState comments = new CommentState();
		int lineStart = 0;

		while (lineStart < source.length()) {
			int lineEnd = lineStart;
			while (lineEnd < source.length() && !isLineBreak(source.charAt(lineEnd))) {
				lineEnd++;
			}

			String line = source.substring(lineStart, lineEnd);
			String masked = maskComments(line, comments);
			int directiveStart = firstNonWhitespace(masked);
			int directiveEnd = directiveStart < 0 ? -1 : directiveStart + directive.length();

			if (directiveStart >= 0 && masked.startsWith(directive, directiveStart)
					&& (directiveEnd == masked.length() || Character.isWhitespace(masked.charAt(directiveEnd)))) {
				result.append(line, 0, directiveStart);
				result.append(replacement);
				result.append(line, directiveEnd, line.length());
			} else {
				result.append(line);
			}

			if (lineEnd == source.length()) {
				break;
			}

			char lineBreak = source.charAt(lineEnd);
			result.append(lineBreak);
			lineStart = lineEnd + 1;
			if (lineBreak == '\r' && lineStart < source.length() && source.charAt(lineStart) == '\n') {
				result.append('\n');
				lineStart++;
			}
		}

		return result.toString();
	}

	private static int firstNonWhitespace(String line) {
		for (int i = 0; i < line.length(); i++) {
			if (!Character.isWhitespace(line.charAt(i))) {
				return i;
			}
		}
		return -1;
	}

	private static boolean isLineBreak(char c) {
		return c == '\n' || c == '\r' || c == '\u000B' || c == '\f' || c == '\u0085' || c == '\u2028' || c == '\u2029';
	}
}
