"""Package buildable public source, excluding local paths, signing keys and reports."""
from pathlib import Path
import zipfile

root = Path(__file__).resolve().parent.parent
destination = root / 'artifacts/vitamins-minerals-public-0.24.1-source.zip'
destination.parent.mkdir(exist_ok=True)
files = [root / name for name in ['README.md', '.gitignore', '.gitattributes', 'build.gradle', 'settings.gradle']]
for name in ['app', 'scripts', 'tests', 'data', 'translations', 'docs', 'media']:
    files.extend(p for p in (root / name).rglob('*') if p.is_file()
                 and not any(part in {'build', '.gradle', '__pycache__'} for part in p.relative_to(root).parts)
                 and p.suffix not in {'.keystore', '.jks', '.pyc', '.apk', '.aab', '.idsig'}
                 and p.name not in {'local-build.json', 'local.properties'})
with zipfile.ZipFile(destination, 'w', zipfile.ZIP_DEFLATED, compresslevel=9) as archive:
    for path in sorted(files):
        archive.write(path, 'vitamins-minerals-public/' + path.relative_to(root).as_posix())
with zipfile.ZipFile(destination) as archive:
    assert archive.testzip() is None
    assert len(archive.namelist()) == len(files)
    assert not any(name.endswith(('.keystore', '.jks', 'local-build.json')) for name in archive.namelist())
print(f'{destination}: {len(files)} files, {destination.stat().st_size} bytes; archive verified')
