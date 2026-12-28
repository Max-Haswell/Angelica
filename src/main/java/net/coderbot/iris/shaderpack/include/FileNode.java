package net.coderbot.iris.shaderpack.include;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import net.coderbot.iris.shaderpack.ShaderSourceUtils;
import net.coderbot.iris.shaderpack.transform.line.LineTransform;

import java.util.Objects;

public class FileNode {
	private final AbsolutePackPath path;
	private final ImmutableList<String> lines;
	private final ImmutableMap<Integer, AbsolutePackPath> includes;

	// NB: The caller is responsible for ensuring that the includes map
	//     is in sync with the lines list.
	private FileNode(AbsolutePackPath path, ImmutableList<String> lines,
					 ImmutableMap<Integer, AbsolutePackPath> includes) {
		this.path = path;
		this.lines = lines;
		this.includes = includes;
	}

	public FileNode(AbsolutePackPath path, ImmutableList<String> lines) {
		this.path = path;
		this.lines = lines;

		AbsolutePackPath currentDirectory = path.parent().orElseThrow(
				() -> new IllegalArgumentException("Not a valid shader file name: " + path));

		this.includes = findIncludes(currentDirectory, lines);
	}

	public AbsolutePackPath getPath() {
		return path;
	}

	public ImmutableList<String> getLines() {
		return lines;
	}

	public ImmutableMap<Integer, AbsolutePackPath> getIncludes() {
		return includes;
	}

	public FileNode map(LineTransform transform) {
		ImmutableList.Builder<String> newLines = ImmutableList.builder();
		int index = 0;

		for (String line : lines) {
			String transformedLine = transform.transform(index, line);

			if (includes.containsKey(index)) {
				if (!Objects.equals(line, transformedLine)) {
					throw new IllegalStateException("Attempted to modify an #include line in LineTransform.");
				}
			}

			newLines.add(transformedLine);
			index += 1;
		}

		return new FileNode(path, newLines.build(), includes);
	}

	private static ImmutableMap<Integer, AbsolutePackPath> findIncludes(AbsolutePackPath currentDirectory,
																		ImmutableList<String> lines) {
		ImmutableMap.Builder<Integer, AbsolutePackPath> foundIncludes = ImmutableMap.builder();
		final String directive = "#include";
		ShaderSourceUtils.CommentState comments = new ShaderSourceUtils.CommentState();

		for (int i = 0; i < lines.size(); i++) {
			String line = ShaderSourceUtils.maskComments(lines.get(i), comments).trim();

			if (!line.startsWith(directive)
					|| line.length() == directive.length()
					|| !Character.isWhitespace(line.charAt(directive.length()))) {
				// Leave malformed directives for the shader compiler instead of
				// failing here with a substring or path exception.
				continue;
			}

			String target = line.substring(directive.length()).trim();
			if (target.isEmpty()) {
				continue;
			}

			final boolean openingQuote = target.startsWith("\"");
			final boolean closingQuote = target.endsWith("\"");
			if (openingQuote != closingQuote || (openingQuote && target.length() == 1)) {
				// Do not silently turn a mismatched quoted path into a different file.
				continue;
			}
			if (openingQuote) {
				target = target.substring(1, target.length() - 1);
				if (target.isEmpty()) {
					continue;
				}
			}

			foundIncludes.put(i, currentDirectory.resolve(target));
		}

		return foundIncludes.build();
	}
}
