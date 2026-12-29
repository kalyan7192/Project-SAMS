
#!/bin/bash

set -u

# Move to project root
cd "$(dirname "$0")/.." || exit 1

INTERVAL=5

echo "======================================"
echo "   AUTOMATIC GIT COMMIT & PUSH"
echo "======================================"
echo "Checking every ${INTERVAL} seconds..."

# Verify Git repository
if ! git rev-parse --is-inside-work-tree >/dev/null 2>&1; then
    echo "ERROR: This folder is not a Git repository."
    exit 1
fi

while true; do

    # Stage all tracked and untracked changes
    git add -A

    if [ $? -ne 0 ]; then
        echo "[$(date)] Staging failed."
        sleep "$INTERVAL"
        continue
    fi

    # Commit only when staged changes exist
    git diff --cached --quiet

    if [ $? -eq 1 ]; then
        MESSAGE="Auto commit: $(date '+%Y-%m-%d at %H:%M:%S')"

        echo "[$(date)] Changes detected. Committing..."

        git commit -m "$MESSAGE"

        if [ $? -eq 0 ]; then
            echo "Commit created successfully."
        else
            echo "Commit failed. Check Git output."
        fi
    fi

    # Push pending commits, including commits from a failed push
    BRANCH=$(git branch --show-current)

    if [ -z "$BRANCH" ]; then
        echo "No current branch. Skipping push."
    elif git remote get-url origin >/dev/null 2>&1; then

        UPSTREAM=$(git rev-parse --abbrev-ref \
            --symbolic-full-name '@{upstream}' 2>/dev/null || true)

        if [ -z "$UPSTREAM" ]; then
            git push -u origin "$BRANCH"
        else
            git push
        fi

        if [ $? -eq 0 ]; then
            echo "[$(date)] GitHub sync successful."
        else
            echo "[$(date)] Push failed. Will retry."
        fi
    else
        echo "No origin remote configured."
    fi

    sleep "$INTERVAL"

done
