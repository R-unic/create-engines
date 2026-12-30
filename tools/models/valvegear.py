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
    """The roller that rides a cam lobe beside the cylinder block, drawn resting on the lobe's back, and the plunger it
    slides on, which runs back into the block. Same frame as the pushrod; the renderer slides it towards the block as the
    nose comes round."""
    roller, plunger, tip = [11, 0, 13.5, 2.5], [10, 3, 12, 7], [12, 6, 14, 8]
    write("cylinder/cam_follower", {"gear": GEAR, "particle": GEAR},
          [painted((7.1, 7, 19), (8.9, 9, 21), roller, roller, roller),
           painted((7.4, 7.4, 15), (8.6, 8.6, 19), plunger, plunger, tip),
           pin((6.5, 7.6, 19.6), (9.5, 8.4, 20.4))])


def cam_link():
    """The two straps from the roller's pin up to the pushrod's, one each side. Drawn standing over the rod, the lower pin
    at the height of the lobes; the renderer moves that end out to the roller."""
    strap, tip = [10, 3, 11, 7.5], [12, 6, 14, 8]
    write("cylinder/cam_link", {"gear": GEAR, "particle": GEAR},
          [painted((x, 7.5, 16.625), (x + 0.3, 12, 17.625), strap, tip, strap) for x in (6.7, 9)])


def pushrod():
    """A pushrod with the eye its link is pinned to at the bottom and a fork at the top, in the frame of the cylinder
    block it runs beside: +Y is the bore, +Z the side the cam is on, the rod runs just off that face up to the rocker on
    the head, whose pin the fork straddles. Centred on the middle of the block across the cam, so the renderer slides it
    to its lobe. The fork's cheeks stop where, at full lift, they just reach the valve stem lying over them."""
    rod, tip, foot, cheek = [10, 3, 12, 10.5], [12, 6, 14, 8], [12, 3, 15, 5], [5, 0, 7, 1.25]
    # Each piece stands on the one below it, not inside it: their sides lie in the same planes
    write("cylinder/pushrod", {"gear": GEAR, "particle": GEAR},
          [painted((7.25, 10.6, 16.25), (8.75, 18, 18), rod, tip, rod),
           painted((7.25, 9.4, 16.25), (8.75, 10.6, 18), cheek, cheek, cheek),
           pin((6.5, 9.6, 16.725), (9.5, 10.4, 17.525)),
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
