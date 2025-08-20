# Pathfinder - IntelliJ IDEA Plugin

A smart file path completion plugin for IntelliJ IDEA that makes it easy to reference project files in Markdown documentation.
Useful if writing instructions for AI coding agents.

https://plugins.jetbrains.com/plugin/28248-pathfinder

## Features

- **Quick File Reference**: Type `@` in any Markdown file to trigger an intelligent file path completion dropdown
- **Smart Filtering**: As you type after `@`, the list filters to show matching files
- **Project-Wide Search**: Searches all indexed files in your current project

## Usage

1. Open any Markdown file (`.md`) in your project
2. Type `@` anywhere in the file
3. A completion dropdown will appear showing all project files
4. Start typing to filter the list (e.g., `@build` to find build-related files)
5. Select a file using arrow keys or mouse
6. Press Enter to insert the relative path

### Example

```markdown
# Project Documentation

The main configuration file is located at @build.gradle.kts
                                          ^
                                          Type @ here to trigger completion

The source code can be found in @src/main/kotlin/
```
@path
## Supported File Types

Currently, the plugin only activates in Markdown files (`.md`). The completion list includes all file types in your project with appropriate icons:

### Build Commands

```bash
# Build the plugin
./gradlew build

# Run the plugin in a sandbox IDE
./gradlew runIde

# Build the distribution ZIP
./gradlew buildPlugin

# Clean build artifacts
./gradlew clean
```