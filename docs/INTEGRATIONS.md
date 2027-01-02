# Scripts and computers

Create: Engine Engineer can be watched from a ComputerCraft computer, and watched and customised from KubeJS scripts.
Neither mod is needed to play, and without it nothing here loads. Watching is **read-only** and sits on the public API
(`com.createengines.api`, frozen at 2.0, see API.md), so it reports the same thing the Display Link and the advancement checks
do: nothing here changes a running engine.

What KubeJS can change is what a pack's data and an addon's blocks can: recipes, the engine's data files and new cylinders,
heads and flywheels (below). The data files themselves are described in [PACKS.md](PACKS.md), and a new kind of engine part
needs Java ([ADDONS.md](ADDONS.md)).

## CC: Tweaked

Wire a computer (or a wired modem, or put one next to it) to a **crankshaft, cylinder, cylinder head, rotor housing or any cell
of a Packed Engine**. Each is a peripheral of type `create_engines_engine`, and every method answers for the **whole engine** the
block belongs to. A method returns `nil` when the block is not part of a built engine or the engine has not reported yet.

| Method | Returns |
|---|---|
| `getEngine()` | a table of everything below |
| `getStatus()` | `stalled`, `cranking`, `coasting`, `running`, `overloaded`, `incomplete` or `broken` |
| `getRpm()` | crank speed |
| `getAvailableTorque()` | stress capacity per RPM at full fuel |
| `getLoadTorque()` | stress per RPM the network asks for |
| `getCylinders()` | working cylinders (or rotor chambers) |
| `getFiring()` | cylinders that fired in the last cycle |
| `getTemperature()` | 0 is ambient, 0.7 a warm engine on a steady load. The degrees Celsius goggles show are `20 + 100 x` this |
| `getOilCondition()` | 0 spent, 1 new |
| `getBoost()` | highest boost of any turbocharger or supercharger, 0 with none |
| `getHealth()` | `healthy`, `rough` or `failing` |
| `getCause()` | the one thing most responsible for the health, or `none` |
| `getFiringOrder()` | the firings of one cycle in order, a table for each (below) |
| `getWear()` | the whole engine's wear, 0 new to 1 spent; 0 with the wear mode off |
| `getParts()` | a table for each part that wears (below) |
| `getService()` | a table for each part that wants servicing, failures first; empty when nothing does (below) |
| `getPack()` | a Packed Engine's size, tanks, battery and sumps; `nil` for a full-size engine (below) |

```lua
local engine = peripheral.find("create_engines_engine")
while true do
  local e = engine.getEngine()
  if e and e.health == "failing" then
    redstone.setOutput("top", true) -- ring a bell, cut the fuel from outside
  end
  sleep(1)
end
```

## Parts, service and packs

`getParts()` and `getService()` give tables with `part`, `wear` (0 to 1) and `x`, `y`, `z`, counted from the crankshaft, or from
a Packed Engine's corner.

| From | `part` | Also |
|---|---|---|
| `getParts()` | `piston`, `rod`, `head`, `gasket`, `plug`, `seals`, `turbo`, `battery` | `failed` |
| `getService()` | `piston`, `rod`, `gasket`, `plug`, `plasma`, `seals`, `turbo`, `battery`, `rod_thrown`, `piston_seized`, `head_broken`, `head_warped`, `gasket_blown`, `seals_failed`, `turbo_failed`, `turbo_leaking`, `no_piston`, `no_rod` | `fix`: `service_kit` or `new_part` |

`getPack()` gives `size` (`third`, `fifth` or `ninth`) and, once the engine inside has been built, `fluids` (each with
`fluid`, `amount` and `capacity` in mB), `battery` (`charge` and `capacity`) if it has one, and `sumps` (`oil`, `used`,
`coolant` and `pilot` in mB) if it has any.

```lua
local engine = peripheral.find("create_engines_engine")
for _, job in ipairs(engine.getService() or {}) do
  print(job.part, math.floor(job.wear * 100) .. "%", job.fix)
end
```

A **Display Link** needs no computer: set it against a crankshaft or any cell of a Packed Engine and pick a source, *Engine Wear*
and *Engine Service List* among them.

## Firing order

`getFiringOrder()` lists what fires in one 720 degree cycle, soonest first: every cylinder a camshaft times, and every rotor
(twice, since it fires once a turn). It is empty when nothing is timed.

| Field | Meaning |
|---|---|
| `angle` | crank degrees into the cycle, 0 up to 720 |
| `cylinder` | the cylinder's number, from 1, counted along the first crank from its west or north end and then along the next. One with no firing keeps its number. The Timing Tool counts only the cylinders it times, so its numbers differ after one it left out |
| `line` | which crankshaft, from 1; more than 1 only with cranks geared together |
| `throw` | which throw along that crankshaft, from 1 |
| `bank` | where the cylinder sits from its throw: `up`, `down`, `north`, `south`, `east`, `west`, two joined as `up-east` in a V, or `rotor` |
| `rotor` | whether it is a Wankel rotor |
| `fired` | whether it burned in its last cycle; false while the engine stands |

To draw it, run **`firingorder`** on the computer: a program that comes with the mod, on every computer's ROM. It shows the
sequence (`1-3-4-2`), the cylinders where they sit on the crank, lighting up in turn, and where in the cycle each firing
falls, slowed to one cycle every three seconds. A cylinder that did not fire is marked. It draws on a monitor if one is
connected and otherwise on the screen; press `q` to stop. `firingorder once` draws it once and ends, `firingorder <name>`
picks one of several engines, and `help firingorder` says the same in game.

A **Display Link** shows the order with no computer at all: set it against a crankshaft and pick *Engine Firing Order*.

## KubeJS

KubeJS 7 on Minecraft 1.21.1 has all of this. The 1.20.1 build's KubeJS has the two watching events, the global and
`event.custom` recipes, and none of the typed recipe, the script's own blocks or the data event.

| To | Use | In |
|---|---|---|
| Hear engines and ask about them | `CreateEnginesEvents.stateChanged`, `.milestone`, `CreateEngines` | server scripts |
| Add and remove refining routes | `event.recipes.create_engines.refining` | server scripts |
| Add fuels and retune parts | `CreateEnginesEvents.data` | server scripts |
| Make cylinders, heads and flywheels | `create_engines:cylinder`, `cylinder_head`, `flywheel` block types | startup scripts |

### Watching engines

```js
CreateEnginesEvents.stateChanged(event => {
  if (event.stalled) console.log(`engine at ${event.pos} stalled`)
})

CreateEnginesEvents.milestone(event => {
  if (event.milestone == 'engine_running') console.log('first engine running')
})

// A read-only look at the engine a block belongs to, or null
let view = CreateEngines.engineAt(level, block.pos)
if (view) console.log(view.status() + ' at ' + view.rpm() + ' rpm')

// The firing order, each firing with the fields above (angle(), cylinder(), crankThrow() for `throw`, and so on)
console.log(CreateEngines.firingOrder(level, block.pos).stream().map(step => step.cylinder()).toList())
```

`stateChanged` has `level`, `pos` (the engine's primary crankshaft), `from` and `to` (lower case state names), `started` and
`stalled`. `milestone` has `level`, `pos` and `milestone`; a script should ignore a milestone name it does not know, since new
ones may be added. Neither event can be cancelled. A script that throws is logged and never stops an engine's tick. The engine
inside a Packed Engine posts neither: it has no crankshaft in the world for `pos` to name, and `engineAt` does not find it.

### Refining routes

```js
ServerEvents.recipes(event => {
  // product, then feed; everything else is optional
  event.recipes.create_engines.refining(Fluid.of('mymod:kerosene', 800), Fluid.sizedIngredientOf('create_engines:diesel', 1000))
    .heat('heated')          // 'none', 'heated' or 'superheated'
    .speed(0.6)
    .catalyst({ ingredient: 'minecraft:glowstone_dust', feed_per_item: 1000 })
})
```

`.compression(true)` and `.bed(true)` ask for a Compression Condenser or a Catalyst Section, as in the file
([DATA.md](DATA.md#refining-recipes)). The whole recipe can also be given as one object, to `refining({...})` or
`event.custom({...})`. Remove a route with `event.remove`, like any recipe.

### Fuels and parts

`CreateEnginesEvents.data` writes the engine's data files from a script, at the start and at each `/reload`. Each method takes
the keys of the file it stands for, which [DATA.md](DATA.md) lists with their ranges.

```js
CreateEnginesEvents.data(event => {
  // A new fuel, by fluid id or by tag ('#c:rocket_fuel'); giving a shipped fuel's id replaces its numbers
  event.fuel('mymod:rocket_fuel', { energy_per_mb: 48, autoignition_temperature: 3.0, air_per_mb: 1.3 })

  // Every plain cylinder (or precision_cylinder, or rotor_housing for the rotary chamber)
  event.partStats('create_engines:cylinder', { friction_static: 0.8 })

  // What a precision part does (bore, head, piston, injector, ...)
  event.partEffects('create_engines:bore', { compression_ratio: 1.35, friction_viscous: 0.7 })

  // Numbers for a block of an addon's or a script's own
  event.partEffects('mypack:racing', { breathing: 1.15 })
  event.partEffect('racing_addon:racing_cylinder', 'mypack:racing')
  event.flywheel('racing_addon:racing_flywheel', { primary_inertia: 0.8, secondary_inertia: 1.5 })

  // What a size of Packed Engine costs, and when the valves open
  event.packFigures('create_engines:fifth_pack_casing', { output: 0.4, fuel: 1.05, cooling: 0.2 })
  event.camProfile('create_engines:valve', { duration: 260 })
})
```

A data map entry (`fuel`, `partStats`, `partEffect`, `flywheel`, `packFigures`) with an unknown id or a value out of range is a
script error naming it. The two file methods are checked when the game reads the file, and `/ce parts` lists a refused one.
These entries sit above the mod's own files and below the pack's `kubejs/data` folder. `/ce fuels` and `/ce parts` show the
result.

### Blocks of your own

A startup script can make a cylinder, a head or a flywheel. It is the mod's own kind of block under your id, so the engine
takes it where it takes ours, with no Java.

```js
StartupEvents.registry('block', event => {
  event.create('mypack:racing_cylinder', 'create_engines:cylinder')
    .partEffect({ compression_ratio: 1.15, friction_viscous: 0.8 })   // numbers, or the id of a part_effects file
    .textures({ frame: 'mypack:block/racing_frame' })
  event.create('mypack:racing_head', 'create_engines:cylinder_head')
    .partEffect('mypack:racing_cylinder')                             // shares the cylinder's numbers
  event.create('mypack:heavy_flywheel', 'create_engines:flywheel')
    .inertia(1.2)                                                     // or .inertia(0.6, 2.0) with a sprung second mass
})
```

- **Effect.** The effect is multiplied in after the precision parts, as an addon's is ([ADDONS.md](ADDONS.md#a-cylinder-of-your-own)),
  and counts once for each cylinder however many of its blocks name it. A cylinder or head with none is a plain one.
- **Flywheel.** One with no `inertia` adds nothing.
- **Look.** Each block starts as the mod's plain one. Retexture it with `.textures({...})` (cylinder: `frame`, `rim`, `glass`;
  head: `side`, `top`, `panel`, `deck`, `cover`), or give a model of your own with `.parentModel(...)` or a file under
  `kubejs/assets`. A flywheel takes a whole model, drawn along the Y axis.
- **The rest.** Hardness, sound, tags, the item and the name work as for any KubeJS block; recipes are ordinary KubeJS
  recipes. Block callbacks such as `rightClick` and `randomTick` are not called.
- Taking a script's block out of the script takes it out of the world, as with any KubeJS block.

## Jade

With [Jade](https://modrinth.com/mod/jade) installed, looking at a **crankshaft, cylinder, cylinder head or rotor housing** shows
the engine's state on the overlay: running, stalled and so on, the speed, the boost when there is any, and the health when it is
rough or failing. It says what the goggles say, in the same words, and works for anyone looking, with or without goggles. The
engine is read through the same read-only API as the peripheral and the KubeJS global. Jade's settings screen lists it as
"Engine state" under Create: Engine Engineer, where it can be switched off. Jade finds the plugin itself; nothing here loads
without it. The overlay is Jade's, so WTHIT and The One Probe are not covered: they have their own plugin systems, not Jade's.

## Energy: other mods' machines

The **Alternator** already makes Forge Energy (FE): it fills a small buffer from its shaft, offers it on every face and pushes it
into any neighbour that takes it. The shaft only feels stress while energy is really being drawn. That is the whole integration:
any mod's energy block, cable or machine that offers the NeoForge energy capability takes it, with no code of ours. The rate is
the `alternatorEnergy` setting (FE per RPM per tick). The Alternator pushes nothing into a **Battery**, which it charges itself.

A **Battery** offers the same capability both ways, at 200 FE to the spark: other mods' wires can draw its bank's charge that
is not set to reserve, and their generators can charge it, as fast as they send, until the bank is full. Nothing else goes the
other way: no mod can feed energy into an engine or the Alternator. The mods this was actually tried with are under "Sound and
shader mods" below and in [COMPAT.md](COMPAT.md).

A bank that a turning Alternator charges (one touching it, or one of its engine's) takes nothing from a wire, so that a cable
cannot feed it the same Alternator's energy and charge it twice for one load. It takes energy again two seconds after the
Alternator stops. Wires can still draw from it.

## Power Grid and Electro Energetics: wires straight onto the terminals

With **Create: Power Grid** or **Create: Electro Energetics** installed (NeoForge 1.21.1), its own wire clips onto the Battery
and the Alternator, with no bridge block between. Each has two terminals: a Battery's are the two posts on its lid (the brass
one positive), an Alternator's are on its top, or on its north side when its shaft stands upright. Power Grid shows the
terminal you point at; its bridge blocks and Electro Energetics' Converter still work as before.

- **A Battery is a real source**: 11.8 V flat to 12.7 V full, with a little resistance of its own (0.25 ohm; 0.4 for a Dry
  Cell, 0.1 for a Large Battery; more when a kind that minds the cold is cold), so it sags under load. A higher voltage across
  it charges it. Wire batteries in series for more volts.
- **The Alternator is a regulated source** of 14.4 V that only gives, and only while its shaft turns. It gives no more than the
  Forge Energy it makes at that speed, and sags when asked for more. Loading it costs the shaft stress as any draw does.
- **The energy is the block's own.** A watt is worth what the other mod's bridges make it worth (its setting), so a wire on a
  terminal and a cable through a bridge move the same energy. A reserve battery gives nothing to a wire, and a bank its
  Alternator is charging takes nothing from one, as for any cable.
- **Goggles** show a wired block's volts and amps (negative while it is charging).
- **Power Grid's FE Inverter** takes only energy pushed into it, so a Battery touching its input face now pushes: the server
  setting `electrical.batteryFeedsInverters` ([CONFIG.md](CONFIG.md)) turns that off.

The rates differ widely between the two mods. Electro Energetics counts 34 W to one FE a tick and builds its machines for
around 100 V, so 12 V moves little energy there: wire batteries in series, or use its Converter to move more. A short across a
Battery is a short: hundreds of watts, and the other mod's wires treat it as such.

## Sound, shader and energy mods

Iris and Sodium, Sound Physics Remastered and AmbientSounds need no integration code. They are rows in the compatibility matrix
(COMPAT.md) so that the engine models, particles and sounds are known to start and draw with each loaded.

Of the energy mods, **Create Crafts & Additions 1.6.0** is tested (its Modular Accumulator and Electric Motor are charged by an
alternator in a GameTest), and so is **Create: Power Grid 0.6.2** (an alternator feeds its FE Inverter, and its Device Connector
charges a battery; its wires also go straight onto the terminals, above). Mekanism's energy cube and Create: New Age were tried and are not claimed: see COMPAT.md. Flux Networks
could not be tried. Other mods that offer Forge Energy should work the same way but are untested.

## Checked how

Each mod has a compatibility-matrix row (`runSmokeAuditKubejs`, `runSmokeAuditCc`, see COMPAT.md): the audit runs with the mod
loaded and fails unless the other mod found this one's plugin or peripheral. For KubeJS the audit posts the public events,
requires a script listener to receive them and checks that a startup script's blocks are drawn; for CC: Tweaked it asks the world for the peripheral on a running engine's
crankshaft and reads the engine through it. What has **not** been checked is a real script or a real computer program run by a
player: the rows prove the wiring, not the wording of the examples above.

The GameTest runs behind the compatibility scores go further: a real computer runs a program that reads an engine, and real
scripts hear one start, add recipes and data, and build and run an engine with a script's own cylinder and head. What each integration does not do is listed in
[COMPAT-CHECKS.md](COMPAT-CHECKS.md).
