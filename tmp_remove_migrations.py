from pathlib import Path
for filename in [
    'c:/Users/sioua/Desktop/piReadySymfony/migrations/Version20260501000001.php',
    'c:/Users/sioua/Desktop/piReadySymfony/migrations/Version20260501000001.tmp.php'
]:
    path = Path(filename)
    if path.exists():
        path.unlink()
        print(f"deleted {filename}")
    else:
        print(f"missing {filename}")
