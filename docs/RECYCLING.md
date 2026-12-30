# Recycling

Parts that wear can be fed to Create's **Crushing Wheels** to get some of their materials back. Written by
`tools/recycling_recipes.py`; change the figures there.

## The chain

1. Crush the part. Copper, zinc, brass and gold come out as nuggets; iron and steel come out as **Engine Scrap**.
2. Wash Engine Scrap with a fan through water for an iron nugget and a quarter chance of a second, or smelt or blast it for one.

## Wear

With the wear mode on (`wear.wearMode`, [CONFIG.md](CONFIG.md)) a worn part returns less. With it off, every part returns as if new.
A turbocharger, rotor housing or battery is recycled as its block item, which keeps its wear when broken.

Numbers are the expected amount per part; a fraction is a chance of one more.

| Part | New to 10% worn | 10% to 35% | 35% to 75% | Over 75%, or broken while failed |
| --- | --- | --- | --- | --- |
| Piston | 9 Engine Scrap | 6.75 Engine Scrap | 4.5 Engine Scrap | 2.25 Engine Scrap |
| Forged piston | 9 Engine Scrap, 3 brass nugget, 2 gold nugget | 6.75 Engine Scrap, 2.25 brass nugget, 1.5 gold nugget | 4.5 Engine Scrap, 1.5 brass nugget, 1 gold nugget | 2.25 Engine Scrap, 0.75 brass nugget, 0.5 gold nugget |
| High compression piston | 15 Engine Scrap, 3 brass nugget, 2 gold nugget | 11.25 Engine Scrap, 2.25 brass nugget, 1.5 gold nugget | 7.5 Engine Scrap, 1.5 brass nugget, 1 gold nugget | 3.75 Engine Scrap, 0.75 brass nugget, 0.5 gold nugget |
| Low compression piston | 9 Engine Scrap, 3 brass nugget, 2 gold nugget | 6.75 Engine Scrap, 2.25 brass nugget, 1.5 gold nugget | 4.5 Engine Scrap, 1.5 brass nugget, 1 gold nugget | 2.25 Engine Scrap, 0.75 brass nugget, 0.5 gold nugget |
| Connecting rod | 4 Engine Scrap | 3 Engine Scrap | 2 Engine Scrap | 1 Engine Scrap |
| Light connecting rod | 3 brass nugget, 0.5 Engine Scrap | 2.25 brass nugget, 0.38 Engine Scrap | 1.5 brass nugget, 0.25 Engine Scrap | 0.75 brass nugget, 0.12 Engine Scrap |
| Heavy connecting rod | 7 Engine Scrap | 5.25 Engine Scrap | 3.5 Engine Scrap | 1.75 Engine Scrap |
| Spark plug | 3 Engine Scrap, 0.25 quartz, 0.25 redstone | 2.25 Engine Scrap, 0.19 quartz, 0.19 redstone | 1.5 Engine Scrap, 0.12 quartz, 0.12 redstone | 0.75 Engine Scrap, 0.06 quartz, 0.06 redstone |
| Plasma injection system | 8 Engine Scrap, 2 gold nugget, 0.25 quartz, 0.25 redstone | 6 Engine Scrap, 1.5 gold nugget, 0.19 quartz, 0.19 redstone | 4 Engine Scrap, 1 gold nugget, 0.12 quartz, 0.12 redstone | 2 Engine Scrap, 0.5 gold nugget, 0.06 quartz, 0.06 redstone |
| Stock gasket | 1.5 paper | 1.12 paper | 0.75 paper | 0.38 paper |
| Cardboard gasket | 0.75 cardboard | 0.56 cardboard | 0.38 cardboard | 0.19 cardboard |
| Rubber gasket | 1 dried kelp | 0.75 dried kelp | 0.5 dried kelp | 0.25 dried kelp |
| Copper gasket | 12 copper nugget, 1 dried kelp | 9 copper nugget, 0.75 dried kelp | 6 copper nugget, 0.5 dried kelp | 3 copper nugget, 0.25 dried kelp |
| Apex seals | 12 Engine Scrap, 6 brass nugget, 6 copper nugget | 9 Engine Scrap, 4.5 brass nugget, 4.5 copper nugget | 6 Engine Scrap, 3 brass nugget, 3 copper nugget | 3 Engine Scrap, 1.5 brass nugget, 1.5 copper nugget |
| Turbocharger | 18 Engine Scrap, 12 brass nugget, 12 copper nugget | 13.5 Engine Scrap, 9 brass nugget, 9 copper nugget | 9 Engine Scrap, 6 brass nugget, 6 copper nugget | 4.5 Engine Scrap, 3 brass nugget, 3 copper nugget |
| Variable turbocharger | 18 Engine Scrap, 18 brass nugget, 12 copper nugget, 3 gold nugget | 13.5 Engine Scrap, 13.5 brass nugget, 9 copper nugget, 2.25 gold nugget | 9 Engine Scrap, 9 brass nugget, 6 copper nugget, 1.5 gold nugget | 4.5 Engine Scrap, 4.5 brass nugget, 3 copper nugget, 0.75 gold nugget |
| Rotor housing | 7 Engine Scrap, 6 brass nugget, 6 copper nugget | 5.25 Engine Scrap, 4.5 brass nugget, 4.5 copper nugget | 3.5 Engine Scrap, 3 brass nugget, 3 copper nugget | 1.75 Engine Scrap, 1.5 brass nugget, 1.5 copper nugget |
| Battery | 6 zinc nugget, 6 copper nugget, 0.75 redstone | 4.5 zinc nugget, 4.5 copper nugget, 0.56 redstone | 3 zinc nugget, 3 copper nugget, 0.38 redstone | 1.5 zinc nugget, 1.5 copper nugget, 0.19 redstone |
| Large battery | 16 zinc nugget, 16 copper nugget, 4 brass nugget, 2 redstone | 12 zinc nugget, 12 copper nugget, 3 brass nugget, 1.5 redstone | 8 zinc nugget, 8 copper nugget, 2 brass nugget, 1 redstone | 4 zinc nugget, 4 copper nugget, 1 brass nugget, 0.5 redstone |
| Dry cell | 6 zinc nugget, 6 copper nugget, 0.75 redstone | 4.5 zinc nugget, 4.5 copper nugget, 0.56 redstone | 3 zinc nugget, 3 copper nugget, 0.38 redstone | 1.5 zinc nugget, 1.5 copper nugget, 0.19 redstone |

## Wrecks

With the wear mode on, a failure leaves something to crush:

- Clearing a thrown rod's wreck with a Service Kit gives **Engine Wreckage**: 3 Engine Scrap.
- Breaking a head that a thrown rod broke, or heat warped, gives a **Scrapped Head**: 3 copper nuggets.

The piston and rod a thrown rod destroyed are still gone, and the Creative Service Kit leaves nothing behind.
