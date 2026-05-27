#!/bin/bash

HOOKS_DIR=".githooks"
GIT_HOOKS_DIR=".git/hooks"

if [ ! -d "$GIT_HOOKS_DIR" ]; then
    echo "Error: .git/hooks directory not found"
    exit 1
fi

echo "Setting up Git hooks..."

for hook in commit-msg pre-commit pre-push; do
    if [ -f "$HOOKS_DIR/$hook" ]; then
        cp "$HOOKS_DIR/$hook" "$GIT_HOOKS_DIR/$hook"
        chmod +x "$GIT_HOOKS_DIR/$hook"
        echo "✓ Installed $hook"
    fi
done

echo ""
echo "Git hooks installed successfully!"
echo ""
echo "Hooks installed:"
echo "  - commit-msg: Validates commit message format"
echo "  - pre-commit: Runs linting and formatting"
echo "  - pre-push: Validates branch name and runs tests"
echo ""
