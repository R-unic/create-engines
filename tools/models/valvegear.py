"""The valve gear: pushrod, rocker and valve."""

from models.core import box, write

# One painted sheet for all three, a patch to each face (tools/generate_valve_gear_texture.py)
GEAR = "create_engines:block/valve_gear"


def painted(a, b, side, top, end):
    """A box wearing its painted patches: one on the faces across the cam, one above and below, one on the faces towards
    and away from the head."""
    return box(a, b, "gear", uv={"east": side, "west": side, "up": top, "down": top, "north": end, "south": end})


def pin(a, b):
    """A brass pin lying across a joint: its two ends and its length."""
    end, length = [14, 0, 16, 2], [6, 10, 9, 11]
    return painted(a, b, end, length, length)


def cam_follower():
    """The bell crank between a cam lobe beside the cylinder block and its pushrod, drawn with the roller's arm upright:
    the renderer tips it on its pin (y 12.5, z 19.5; PushrodGeometry.BELL_Y and BELL_Z) so the roller, 4.5 below, stays
    on the lobe and the other arm, 2.7 towards the block, raises the rod's foot. Same frame as the pushrod."""
    roller, arm, tip, boss = [11, 0, 13.5, 2.5], [10, 3, 12, 7], [12, 6, 14, 8], [6, 3, 9, 5]
    wheel = painted((7.1, 7.1, 18.6), (8.9, 8.9, 20.4), roller, roller, roller)
    # A second square an eighth of a turn round, a hair narrower so no two faces share a plane: the roller reads round
    rim = painted((7.11, 7.1, 18.6), (8.89, 8.9, 20.4), roller, roller, roller)
    rim["rotation"] = {"origin": [8, 8, 19.5], "axis": "x", "angle": 45}
    write("cylinder/cam_follower", {"gear": GEAR, "particle": GEAR},
          [wheel, rim,
           painted((7.3, 8, 19), (8.7, 11.5, 20), arm, tip, arm),
           painted((7.2, 11.5, 18.5), (8.8, 13.5, 20.5), boss, boss, boss),
           painted((7.3, 12, 16.4), (8.7, 13, 18.5), [0, 0, 5, 1.5], [0, 2, 2, 7], [0, 0, 2, 1.5]),
           pin((6.9, 7.6, 19.1), (9.1, 8.4, 19.9)),
           pin((6.5, 12.1, 19.1), (9.5, 12.9, 19.9)),
           pin((6.9, 12.1, 16.4), (9.1, 12.9, 17.2))])


def cam_bracket():
    """The two struts that hold a bell crank's pin, one each side of it, running up from the block's face below at an
    eighth of a turn. Same frame as the pushrod; it never moves."""
    strut, tip = [10, 3, 11, 7.5], [12, 6, 14, 8]
    struts = []
    for x in (6.6, 8.9):
        # 4.95 long and turned about the pin's end, so the other reaches the block's face 3.5 below
        strap = painted((x, 12, 14.55), (x + 0.5, 13, 19.5), strut, strut, tip)
        strap["rotation"] = {"origin": [x, 12.5, 19.5], "axis": "x", "angle": -45}
        struts.append(strap)
    write("cylinder/cam_bracket", {"gear": GEAR, "particle": GEAR}, struts)


def pushrod():
    """A pushrod standing on the eye pinned to its bell crank, with a fork at the top, in the frame of the cylinder block
    it runs beside: +Y is the bore, +Z the side the cam is on, the rod runs just off that face up to the rocker on the
    head, whose pin the fork straddles. Centred on the middle of the block across the cam, so the renderer slides it to
    its lobe. The fork's cheeks stop where, at full lift, they just reach the valve stem lying over them."""
    rod, tip, foot, cheek = [10, 3, 12, 10.5], [12, 6, 14, 8], [12, 3, 15, 5], [5, 0, 7, 1.25]
    # Each piece stands on the one below it, not inside it: their sides lie in the same planes
    write("cylinder/pushrod", {"gear": GEAR, "particle": GEAR},
          [painted((7.25, 13.2, 16.25), (8.75, 18, 17.75), rod, tip, rod),
           painted((7.25, 11.6, 16.25), (8.75, 13.2, 17.75), cheek, cheek, cheek),
           pin((6.5, 11.8, 16.42), (9.5, 12.6, 17.22)),
           painted((6.6, 18, 16.25), (9.4, 19.25, 18), foot, foot, foot),
           painted((6.6, 19.25, 16.25), (7, 20.5, 18), cheek, cheek, cheek),
           painted((9, 19.25, 16.25), (9.4, 20.5, 18), cheek, cheek, cheek)])


def valve():
    """A valve's stem and head, standing on the face it is pushed into: a cam at the head works it straight, a rocker
    works it lying towards the cam."""
    stem, tip, face, edge = [10, 3, 12, 6.5], [12, 6, 14, 8], [6, 6, 9, 9], [6, 10, 9, 10.75]
    write("cylinder_head/valve", {"gear": GEAR, "particle": GEAR},
          [painted((7.25, -2, 7.25), (8.75, 1.5, 8.75), stem, tip, stem),
           painted((6.5, 1.5, 6.5), (9.5, 2.25, 9.5), edge, face, edge)])


def rocker():
    """A rocker arm, in the frame of the head it sits on: +Y is the bore, +Z the side its cam is on. It pivots about a pin
    inside the head (at y 4, z 14) and the arm comes out of the head's face. Through it goes the pin the pushrod's fork
    holds, 3.1 pixels out from the pivot (PushrodGeometry.CONTACT_PX), so pin and fork rise together. The tappet standing
    on the heavy heel at its end presses the valve stem above the arm into the head as it tips. No wider than 3 pixels,
    so the intake's and the exhaust's never overlap."""
    heel_pin, post, pad = [14, 0, 16, 2], [3, 3, 5, 7], [6, 3, 9, 5]
    write("cylinder_head/rocker", {"gear": GEAR, "particle": GEAR},
          [painted((7, 3.25, 14), (9, 4.75, 19), [0, 0, 5, 1.5], [0, 2, 2, 7], [0, 0, 2, 1.5]),
           painted((6.75, 3, 19), (9.25, 5.5, 21), [5, 0, 7, 2.5], [8, 0, 10.5, 2], [11, 0, 13.5, 2.5]),
           painted((6.6, 3.5, 19.5), (9.4, 5, 20.5), heel_pin, heel_pin, heel_pin),
           painted((7.25, 5.5, 19.5), (8.75, 8.75, 20.75), post, post, post),
           painted((6.75, 6.5, 19.25), (9.25, 8.5, 19.75), pad, pad, pad),
           pin((6.5, 3.6, 16.6), (9.5, 4.4, 17.6))])
