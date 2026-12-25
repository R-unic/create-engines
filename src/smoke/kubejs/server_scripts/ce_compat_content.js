// The parts of the KubeJS surface that are 1.21.1's alone: the typed refining recipe and the data event.
// CompatScriptContentGameTests reads what they add, and the scoreboard marks below.
let refused = false

CreateEnginesEvents.data(event => {
  // A fluid nothing else in the run burns
  event.fuel('create:tea', { energy_per_mb: 30, autoignition_temperature: 2.5, air_per_mb: 1.2 })
  event.partEffects('kubejs:ce_compat_data_bore', { compression_ratio: 1.1 })
  event.partEffect('kubejs:ce_compat_bare_cylinder', 'kubejs:ce_compat_data_bore')
  event.flywheel('kubejs:ce_compat_bare_flywheel', { primary_inertia: 0.4 })
  // All ones, so no rotary engine of the run changes
  event.partStats('create_engines:rotor_housing', { inertia: 1 })

  try {
    event.fuel('create_engines:no_such_fluid', { energy_per_mb: 30, autoignition_temperature: 2.5, air_per_mb: 1.2 })
  } catch (error) {
    refused = true
  }
})

ServerEvents.loaded(event => {
  event.server.runCommandSilent('scoreboard objectives add ce_compat dummy')
  if (refused) event.server.runCommandSilent('scoreboard players set data_refused ce_compat 1')
})

ServerEvents.recipes(event => {
  event.recipes.create_engines.refining(Fluid.of('create_engines:diesel', 102), Fluid.sizedIngredientOf('create:chocolate', 1000))
    .speed(0.5)
    .catalyst({ ingredient: 'minecraft:blaze_powder', feed_per_item: 500 })
    .id('kubejs:ce_compat_typed')
})
