
from pathlib import Path

# ==================================================
# CONFIGURATION
# ==================================================

PROJECT_DIR = Path(__file__).resolve().parent
OUTPUT_FILE = PROJECT_DIR / "PROJET_COMPLET.txt"

IGNORED_DIRS = {
    "target",
    ".idea",
    ".git",
    ".vscode",
    "node_modules",
    "__pycache__",
    ".gradle"
}

IGNORED_EXTENSIONS = {
    ".class",
    ".jar",
    ".war",
    ".log",
    ".pyc",
    ".png",
    ".jpg",
    ".jpeg",
    ".gif",
    ".ico",
    ".pdf",
    ".zip",
    ".exe",
    ".dll",
    ".so"
}

# Extensions textuelles à exporter.
TEXT_EXTENSIONS = {
    ".java", ".xml", ".json", ".properties",
    ".yml", ".yaml", ".toml", ".txt",
    ".md", ".sql", ".bat", ".ps1", ".sh",
    ".csv", ".html", ".css", ".js", ".ts",
    ".gitignore", ".editorconfig", ".cfg",
    ".conf", ".gradle", ".kt", ".fxml",
    ".graphql", ".proto"
}

MAX_FILE_SIZE = 2 * 1024 * 1024  # 2 Mo


# ==================================================
# ARBORESCENCE
# ==================================================

def should_ignore(path):
    return any(part in IGNORED_DIRS for part in path.parts)


def get_tree():
    lines = []

    for path in sorted(PROJECT_DIR.rglob("*")):
        if path == OUTPUT_FILE or should_ignore(path.relative_to(PROJECT_DIR)):
            continue

        relative = path.relative_to(PROJECT_DIR)
        depth = len(relative.parts) - 1

        if path.is_file():
            lines.append(
                "    " * depth + "📄 " + path.name
            )
        elif path.is_dir():
            lines.append(
                "    " * depth + "📁 " + path.name + "/"
            )

    return "\n".join(lines)


# ==================================================
# EXPORT DES FICHIERS
# ==================================================

def export_files():
    exported = 0

    with OUTPUT_FILE.open("w", encoding="utf-8") as output:

        output.write("=" * 80 + "\n")
        output.write("EXPORT COMPLET DU PROJET\n")
        output.write("=" * 80 + "\n\n")

        # Arborescence
        output.write("ARBORESCENCE DU PROJET\n")
        output.write("=" * 80 + "\n\n")
        output.write(get_tree())
        output.write("\n\n")

        # Contenu des fichiers
        for path in sorted(PROJECT_DIR.rglob("*")):

            if not path.is_file():
                continue

            relative = path.relative_to(PROJECT_DIR)

            if path == OUTPUT_FILE or should_ignore(relative):
                continue

            if path.suffix.lower() in IGNORED_EXTENSIONS:
                continue

            if path.suffix.lower() not in TEXT_EXTENSIONS:
                continue

            if path.stat().st_size > MAX_FILE_SIZE:
                print(f"[IGNORÉ - TROP VOLUMINEUX] {relative}")
                continue

            try:
                content = path.read_text(encoding="utf-8")

                output.write("\n\n")
                output.write("=" * 80 + "\n")
                output.write(f"FICHIER : {relative}\n")
                output.write("=" * 80 + "\n\n")
                output.write(content)
                output.write("\n")

                exported += 1
                print(f"[OK] {relative}")

            except (UnicodeDecodeError, OSError) as error:
                print(f"[ERREUR] {relative} : {error}")

    print("\n" + "=" * 50)
    print(f"EXPORT TERMINÉ : {exported} fichiers")
    print(f"FICHIER GÉNÉRÉ : {OUTPUT_FILE}")
    print("=" * 50)


if __name__ == "__main__":
    export_files()
