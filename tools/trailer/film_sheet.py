"""Puts film stills side by side on one sheet, to look at a run of the film stage without opening sixty pictures.

    python tools/trailer/film_sheet.py OUT.png NAME [NAME ...] [--from FOLDER] [--across N]

NAME is a still's name in tools/trailer/film/stage.txt. FOLDER is the run's screenshots folder; by default the private copy's,
../create-engines-film/run/showcase-shaders/screenshots. Needs ffmpeg.
"""
import argparse
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SHOTS = ROOT.parent / 'create-engines-film' / 'run' / 'showcase-shaders' / 'screenshots'
WIDTH = 960


def layout(count, across):
    """Where each picture goes, as ffmpeg's xstack wants it."""
    places = []
    for i in range(count):
        column, row = i % across, i // across
        x = '+'.join(f'w{c}' for c in range(column)) or '0'
        y = '+'.join('h0' for _ in range(row)) or '0'
        places.append(f'{x}_{y}')
    return '|'.join(places)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('out')
    parser.add_argument('names', nargs='+')
    parser.add_argument('--from', dest='folder', type=Path, default=SHOTS)
    parser.add_argument('--across', type=int, default=2)
    args = parser.parse_args()
    files = [args.folder / f'film_{name}.png' for name in args.names]
    missing = [f.name for f in files if not f.is_file()]
    if missing:
        sys.exit(f'not in {args.folder}: {", ".join(missing)}')
    command = ['ffmpeg', '-v', 'error', '-y']
    for f in files:
        command += ['-i', str(f)]
    scaled = ''.join(f'[{i}]scale={WIDTH}:-2[s{i}];' for i in range(len(files)))
    if len(files) == 1:
        graph = f'[0]scale={WIDTH * args.across}:-2'
    else:
        graph = scaled + ''.join(f'[s{i}]' for i in range(len(files))) \
            + f'xstack=inputs={len(files)}:layout={layout(len(files), args.across)}:fill=black'
    subprocess.run(command + ['-filter_complex', graph, '-frames:v', '1', args.out], check=True)


if __name__ == '__main__':
    main()
