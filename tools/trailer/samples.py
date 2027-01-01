"""Fetches the free recorded instruments the film's music is played on (score.py), into run/trailer/samples/.

    python tools/trailer/samples.py            fetches what is missing
    python tools/trailer/samples.py --list     says what would be fetched, and its size

Every library is CC0 (public domain): nobody has to be credited, and film/credits.txt credits them all the same. Each is pinned
to a commit, so the music renders the same next year. Only the files the score plays are fetched, each library into its own
folder; nothing here is committed, and nothing fetched is ever run: ffmpeg reads the audio, and that is all.
"""
import argparse
import json
import re
import sys
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path
from typing import NamedTuple

FOLDER = Path(__file__).resolve().parents[2] / "run" / "trailer" / "samples"
AGENT = {"User-Agent": "sample-fetcher"}


class Library(NamedTuple):
    repo: str
    commit: str
    wanted: tuple  # regular expressions a file's whole path must match


LIBRARIES = {
    "drums": Library("sfzinstruments/karoryfer.big-rusty-drums", "f07ce00df34a46b6b08375be56fe116cf15782bc", (
        r"Samples/kick_24/kick/(kick|oh)/k_vl\d+_rr\d\.flac",
        r"Samples/snare_14/center/(top|oh)/sn_center_vl\d+_rr\d\.flac",
        r"Samples/hihat_14/(cl|open|qo)/(cl|oh)/ht_\w+_vl\d_rr\d\.flac",
        r"Samples/crash_17/cr/(cl|oh)/cr_vl[345]_rr\d\.flac",
        r"Samples/ride_22/bl/(cl|oh)/rd_bl_vl[34]_rr\d\.flac",
        r"Samples/tom_(14|18)/center/(cl|oh)/t1[48]_vl[4-8]_rr\d\.flac",
    )),
    "guitars": Library("sfzinstruments/karoryfer.black-and-green-guitars", "b3b3249d37dc977a1a297bd2dc053e6d9b6b805c", (
        r"Samples/(black|green)/stac/staccato_[a-g]b?[345]_rr[12]\.wav",
        r"Samples/(black|green)/ord/twang_[a-g]b?[3456]_f_rr[12]\.wav",
        r"Samples/green/hammer/hammer_[a-g]b?[456]_rr[12]\.wav",
    )),
    "baritone": Library("sfzinstruments/karoryfer.bear-sax", "7abb3c652525a15dfac80e1b5dfbba9964ee568f", (
        r"Samples/[a-g]b?[123]_vl[34]_rr\d\.wav",
        r"Samples/[a-g]b?[123]_looped_f\.wav",
    )),
    "alto": Library("sfzinstruments/karoryfer.weresax", "a4d756b21d2a573aca0d840cce7e71ba5effd4c6", (
        r"Samples/alto/[a-g]b?[234]_f_rr[12]_cnd\.wav",
    )),
    "bass": Library("sfzinstruments/karoryfer.black-and-blue-basses", "6e7d674cdb41be7a54dbccb15472401ad01099b9", (
        r"Samples/darkblack/reg/darkblack_[a-g]b?[123]_(f|mf)_rr[12]\.wav",
    )),
    "orchestra": Library("sgossner/VSCO-2-CE", "52ceb8232052f43e60090dbdccc6eff7d0252ac2", (
        r"Brass/Trumpet/stac/Sum_SHTrumpet_stac_[A-G]#?\d_v[23]_rr[12]\.wav",
        r"Brass/Trumpet/sus/Sum_SHTrumpet_sus_[A-G]#?\d_v3_rr1\.wav",
        r"Brass/Tenor Trombone/stac/tenortbn_stac_[A-G]#?\d_v\d_rr[12]\.wav",
        r"Brass/Tenor Trombone/sus/tenortbn_sus_[A-G]#?\d_v\d_1\.wav",
        r"Brass/F Horn/sus/MOHorn_sus_[A-G]#?\d_v3_1\.wav",
        r"Strings/(Violin|Viola|Cello) Section/[Ss]pic/\w*[Ss]pic_[A-G]#?\d_v2_(rr|RR)[12]\.wav",
        r"Percussion/Glock/glock_medium_[A-G]\d\.wav",
        r"Percussion/Timpani/Timpani\d_Hit_v\d_rr[12]_Sum\.wav",
        r"VSCO 1 Percussion/varMetal/Gong/gong_hit_ff?\.wav",
    )),
    "percussion": Library("sgossner/VCSL", "7f9e4b50cf48d03092cbcb8091c77bc67cd81409", (
        r"Idiophones/Struck Idiophones/Claps/Clap_rr\d+\.wav",
        r"Idiophones/Struck Idiophones/Tambourine 1/Tamb1_Hit_v\d_rr\d_Mid\.wav",
        r"Idiophones/Struck Idiophones/Anvil/Anvil_Hit\d_v\d_rr\d_Mid\.wav",
    )),
}


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=AGENT), timeout=120) as response:
        return response.read()


def listed(library):
    """The library's files that the score wants, as (path, size). The tree is kept beside them so it is asked for once."""
    tree = json.loads(get(f"https://api.github.com/repos/{library.repo}/git/trees/{library.commit}?recursive=1"))
    if tree.get("truncated"):
        sys.exit(f"{library.repo}: GitHub cut its file list short")
    patterns = [re.compile(p) for p in library.wanted]
    found = [(f["path"], f["size"]) for f in tree["tree"] if f["type"] == "blob" and any(p.fullmatch(f["path"]) for p in patterns)]
    for pattern in patterns:
        if not any(pattern.fullmatch(path) for path, _ in found):
            sys.exit(f"{library.repo}: nothing matches {pattern.pattern}")
    return found


def fetch(name, library, path, size):
    """One file, under run/trailer/samples/<name>/; a part file is renamed only when it is whole."""
    parts = path.split("/")
    if any(part in ("", ".", "..") or "\\" in part or ":" in part for part in parts):
        sys.exit(f"{library.repo}: a path that would leave its folder: {path}")
    out = FOLDER.joinpath(name, *parts)
    if out.is_file() and out.stat().st_size == size:
        return 0
    out.parent.mkdir(parents=True, exist_ok=True)
    data = get(f"https://raw.githubusercontent.com/{library.repo}/{library.commit}/{urllib.parse.quote(path)}")
    if len(data) != size:
        sys.exit(f"{library.repo}: {path} came as {len(data)} bytes, not {size}")
    part = out.with_name(out.name + ".part")
    part.write_bytes(data)
    part.replace(out)
    return 1


def main():
    parser = argparse.ArgumentParser(description="Fetches the free samples the film's music is played on.")
    parser.add_argument("--list", action="store_true", help="say what would be fetched, and fetch nothing")
    args = parser.parse_args()
    with ThreadPoolExecutor(max_workers=8) as pool:
        for name, library in LIBRARIES.items():
            files = listed(library)
            print(f"{name}: {len(files)} files, {sum(s for _, s in files) / 1e6:.0f} MB")
            if not args.list:
                new = sum(pool.map(lambda f: fetch(name, library, *f), files))
                print(f"{name}: {new} fetched into {FOLDER / name}")


if __name__ == "__main__":
    main()
