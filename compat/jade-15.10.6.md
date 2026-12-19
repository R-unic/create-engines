# Jade 15.10.6: 76.0% (19/25)

**A score is not a verdict on your game.** Below 100% does not mean you will see a problem: what failed may be
something you never use, or something only the test machine runs into. And 100% does not mean you will see none: a score
covers only what its checks try, not every way of playing the two together.

[The run that made this score](https://github.com/R-unic/create-engines/actions/runs/50464802351), with its logs and reports.

## Failed checks

~~~text
The overlay shows an engine's temperature: the overlay has no temperature line
The overlay shows an engine's load: the overlay has no load line
The overlay shows the condition of an engine's oil: the oil's condition is sent to the overlay and never shown
The overlay shows a transmission's gear: this mod gives Jade nothing for a transmission
~~~

## Failed GameTests

~~~text
dryenginerunsslowerthananoiledone failed at 3801288, -60, 5706776! A dry engine should top out well below an oiled one's 150+: EngineSummary[state=RUNNING, rpm=406.20865, availableTorque=3.590726, loadTorque=0.0, fuelPerMinute=19.906176, ripple=0.12924406, firing=1, cylinders=1, inertia=0.65, lubrication=0.0, starterEngaged=false, firingAngles=[F@453105c4, lines=1, thinning=0.0, roughness=0.385461 ...
~~~

## Errors in the log

~~~text
[19Dec2026 08:31:48.565] [Netty Local Client IO #0/ERROR] [net.minecraft.network.Connection/]: Exception caught in connection
[19Dec2026 08:31:49.037] [Netty Local Client IO #0/ERROR] [net.minecraft.CrashReport/]: Negative index in crash report handler (22/27)
[19Dec2026 08:31:49.043] [Netty Local Client IO #0/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 14377ba2-ff26-4187-87ec-689b0f6d8a55
[19Dec2026 08:31:49.287] [Render thread/ERROR] [net.minecraft.client.Minecraft/FATAL]: Reported exception thrown!
[19Dec2026 08:31:50.290] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID ef11f0f4-c49a-48a0-b690-3809a76b4cff
[19Dec2026 08:31:50.298] [Render thread/FATAL] [net.neoforged.neoforge.common.NeoForgeMod/]: Preparing crash report with UUID 0ea2259e-b00e-4e05-af0f-3013000ab41b
~~~
