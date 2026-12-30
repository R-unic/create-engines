"""Writes the recycling recipes and docs/RECYCLING.md from the table below: python tools/recycling_recipes.py

Each part is crushed into nuggets of its own metals, with iron and steel coming out as Engine Scrap, washed or smelted back to iron.
The figures are for a new part; a worn one returns a share of them, by the bands below. With the wear mode off every part counts as new
(see content/WornPartIngredient). RecyclingRecipesTest holds every return below what the part costs to make.
"""
import json
import os

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..')
RECIPES = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'create_engines', 'recipe')
DOC = os.path.join(ROOT, 'docs', 'RECYCLING.md')

# name, wear above, wear up to, share of the new part's return, how the doc says it
BANDS = (
    ('new', None, 0.10, 1.0, 'New to 10% worn'),
    ('light', 0.10, 0.35, 0.75, '10% to 35%'),
    ('heavy', 0.35, 0.75, 0.5, '35% to 75%'),
    ('spent', 0.75, 1.0, 0.25, 'Over 75%, or broken while failed'),
)

SCRAP = 'create_engines:engine_scrap'
IRON = 'minecraft:iron_nugget'
COPPER = 'create:copper_nugget'
ZINC = 'create:zinc_nugget'
BRASS = 'create:brass_nugget'
GOLD = 'minecraft:gold_nugget'
REDSTONE = 'minecraft:redstone'
QUARTZ = 'minecraft:quartz'

NAMES = {SCRAP: 'Engine Scrap', COPPER: 'copper nugget', ZINC: 'zinc nugget', BRASS: 'brass nugget', GOLD: 'gold nugget',
         REDSTONE: 'redstone', QUARTZ: 'quartz', 'minecraft:paper': 'paper', 'create:cardboard': 'cardboard',
         'minecraft:dried_kelp': 'dried kelp'}

# The parts that wear: what a new one is crushed into, as expected numbers per part
PARTS = {
    'piston': {SCRAP: 9},
    'forged_piston': {SCRAP: 9, BRASS: 3, GOLD: 2},
    'high_compression_piston': {SCRAP: 15, BRASS: 3, GOLD: 2},
    'low_compression_piston': {SCRAP: 9, BRASS: 3, GOLD: 2},
    'connecting_rod': {SCRAP: 4},
    'light_connecting_rod': {BRASS: 3, SCRAP: 0.5},
    'heavy_connecting_rod': {SCRAP: 7},
    'spark_plug': {SCRAP: 3, QUARTZ: 0.25, REDSTONE: 0.25},
    'plasma_injection_system': {SCRAP: 8, GOLD: 2, QUARTZ: 0.25, REDSTONE: 0.25},
    'stock_gasket': {'minecraft:paper': 1.5},
    'cardboard_gasket': {'create:cardboard': 0.75},
    'rubber_gasket': {'minecraft:dried_kelp': 1},
    'copper_gasket': {COPPER: 12, 'minecraft:dried_kelp': 1},
    'apex_seals': {SCRAP: 12, BRASS: 6, COPPER: 6},
    'turbocharger': {SCRAP: 18, BRASS: 12, COPPER: 12},
    'variable_turbocharger': {SCRAP: 18, BRASS: 18, COPPER: 12, GOLD: 3},
    'rotor_housing': {SCRAP: 7, BRASS: 6, COPPER: 6},
    'battery': {ZINC: 6, COPPER: 6, REDSTONE: 0.75},
    'large_battery': {ZINC: 16, COPPER: 16, BRASS: 4, REDSTONE: 2},
    'dry_cell': {ZINC: 6, COPPER: 6, REDSTONE: 0.75},
}

# What a failure leaves behind: no wear, one recipe each
WRECKS = {
    'engine_wreckage': {SCRAP: 3},
    'scrapped_head': {COPPER: 3},
}


def results(amounts, share):
    """Create's result list for these expected amounts times the share: whole items certain, the rest by chance."""
    out = []
    for item, amount in amounts.items():
        total = round(amount * share, 2)
        whole = int(total)
        if whole:
            out.append({'count': whole, 'id': item} if whole > 1 else {'id': item})
        chance = round(total - whole, 2)
        if chance:
            out.append({'chance': chance, 'id': item})
    assert len(out) <= 7, 'Create crushes into seven results at most'
    return out


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def crushing(ingredient, out):
    return {'type': 'create:crushing', 'ingredients': [ingredient], 'processing_time': 100, 'results': out}


def amount(value):
    return ('%g' % round(value, 2))


def table():
    lines = ['| Part | ' + ' | '.join(band[4] for band in BANDS) + ' |', '| --- |' + ' --- |' * len(BANDS)]
    for part, amounts in PARTS.items():
        cells = [', '.join('%s %s' % (amount(n * band[3]), NAMES[i]) for i, n in amounts.items()) for band in BANDS]
        lines.append('| %s | %s |' % (part.replace('_', ' ').capitalize(), ' | '.join(cells)))
    return '\n'.join(lines)


def doc():
    return '''# Recycling

Parts that wear can be fed to Create's **Crushing Wheels** to get some of their materials back. Written by
`tools/recycling_recipes.py`; change the figures there.

## The chain

1. Crush the part. Copper, zinc, brass and gold come out as nuggets; iron and steel come out as **Engine Scrap**.
2. Wash Engine Scrap with a fan through water for an iron nugget and a quarter chance of a second, or smelt or blast it for one.

## Wear

With the wear mode on (`wear.wearMode`, [CONFIG.md](CONFIG.md)) a worn part returns less. With it off, every part returns as if new.
A turbocharger, rotor housing or battery is recycled as its block item, which keeps its wear when broken.

Numbers are the expected amount per part; a fraction is a chance of one more.

%s

## Wrecks

With the wear mode on, a failure leaves something to crush:

- Clearing a thrown rod's wreck with a Service Kit gives **Engine Wreckage**: %s Engine Scrap.
- Breaking a head that a thrown rod broke, or heat warped, gives a **Scrapped Head**: %s copper nuggets.

The piston and rod a thrown rod destroyed are still gone, and the Creative Service Kit leaves nothing behind.
''' % (table(), amount(WRECKS['engine_wreckage'][SCRAP]), amount(WRECKS['scrapped_head'][COPPER]))


def main():
    for part, amounts in PARTS.items():
        for band, above, up_to, share, _ in BANDS:
            ingredient = {'type': 'create_engines:worn_part', 'item': 'create_engines:' + part}
            if above is not None:
                ingredient['above'] = above
            ingredient['up_to'] = up_to
            write(os.path.join(RECIPES, 'crushing', 'recycle', '%s_%s.json' % (part, band)),
                  crushing(ingredient, results(amounts, share)))
    for wreck, amounts in WRECKS.items():
        write(os.path.join(RECIPES, 'crushing', 'recycle', wreck + '.json'),
              crushing({'item': 'create_engines:' + wreck}, results(amounts, 1)))
    scrap = {'item': SCRAP}
    write(os.path.join(RECIPES, 'splashing', 'engine_scrap.json'),
          {'type': 'create:splashing', 'ingredients': [scrap], 'results': [{'id': IRON}, {'chance': 0.25, 'id': IRON}]})
    for kind, ticks in (('smelting', 200), ('blasting', 100)):
        write(os.path.join(RECIPES, 'iron_nugget_from_%s_engine_scrap.json' % kind), {
            'type': 'minecraft:' + kind, 'category': 'misc', 'cookingtime': ticks, 'experience': 0.1,
            'ingredient': scrap, 'result': {'id': IRON}})
    with open(DOC, 'w', encoding='utf-8', newline='\n') as f:
        f.write(doc())


if __name__ == '__main__':
    main()
